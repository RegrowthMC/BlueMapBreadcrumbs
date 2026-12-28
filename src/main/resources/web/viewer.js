(() => {
    "use strict";
    const STORAGE_KEY = "bluemap-breadcrumbs-history-seconds";

    function validHistory(data) {
        const h = data?.breadcrumbs;
        return h?.schema === 1 && typeof h.epoch === "string" && h.epoch.length > 0
            && Number.isSafeInteger(h.frame) && h.frame >= 0
            && Number.isFinite(h.retentionSeconds) && h.retentionSeconds > 0
            && Array.isArray(data.line) && Array.isArray(h.agesMillis)
            && h.agesMillis.length === data.line.length
            && h.agesMillis.every(age => Number.isFinite(age) && age >= 0);
    }

    function createHistoryFilter(getSeconds, now = () => performance.now(), frames = new WeakMap()) {
        return {
            apply(marker, incoming) {
                if (!validHistory(incoming)) {
                    frames.delete(marker);
                    return {data: incoming, visible: true};
                }
                const time = now();
                let entry = frames.get(marker);
                const h = incoming.breadcrumbs;
                if (!entry) {
                    entry = {data: incoming, received: time, oldEpochs: new Set()};
                    frames.set(marker, entry);
                } else {
                    const current = entry.data.breadcrumbs;
                    // Duplicate and out-of-order frames must not give old points a new lifetime.
                    if (h.epoch === current.epoch && h.frame > current.frame) {
                        entry.data = incoming;
                        entry.received = time;
                    } else if (h.epoch !== current.epoch && !entry.oldEpochs.has(h.epoch)) {
                        entry.oldEpochs.add(current.epoch);
                        entry.data = incoming;
                        entry.received = time;
                    }
                }
                const data = entry.data;
                const history = data.breadcrumbs;
                const preference = getSeconds();
                const seconds = Math.min(preference > 0 ? preference : history.retentionSeconds, history.retentionSeconds);
                const elapsed = Math.max(0, time - entry.received);
                const line = data.line.filter((_, i) => history.agesMillis[i] + elapsed < seconds * 1000);
                return {data: {...data, line: line.length >= 2 ? line : data.line}, visible: line.length >= 2};
            },
            original(marker) { return frames.get(marker)?.data; }
        };
    }

    function readPreference(storage) {
        try {
            const value = Number(storage?.getItem(STORAGE_KEY));
            return Number.isFinite(value) && value > 0 ? value : 0;
        } catch (_) { return 0; }
    }

    function install(window) {
        const app = window.bluemap;
        const LineMarker = window.BlueMap?.LineMarker;
        if (!app?.mapViewer?.markers || !LineMarker?.prototype?.updateFromData) return;
        // Reinstalling the viewer must not give the same frame a new lifetime.
        const frames = window.bluemapBreadcrumbsViewer?.dispose() ?? new WeakMap();
        let storage;
        try { if (app.settings?.useCookies) storage = window.localStorage; } catch (_) { /* session-only */ }
        let seconds = readPreference(storage);
        let currentCap = Infinity;
        const filter = createHistoryFilter(() => seconds > 0 ? Math.min(seconds, currentCap) : currentCap,
            () => window.performance.now(), frames);
        let disposed = false;
        let timer;
        let watchedSet;
        const original = LineMarker.prototype.updateFromData;
        const currentSet = () => app.mapViewer.markers.markerSets.get("breadcrumbs");
        const wrapper = function (data) {
            // A later add-on can still hold this wrapper after disposal.
            if (disposed || this.parent?.data?.id !== "breadcrumbs") return original.call(this, data);
            if (!validHistory(data)) {
                const wasFiltered = !!filter.original(this);
                filter.apply(this, data);
                original.call(this, data);
                if (wasFiltered) this.line.visible = true;
                return;
            }
            const filtered = filter.apply(this, data);
            original.call(this, filtered.data);
            this.line.visible = filtered.visible;
            if (timer === undefined) timer = window.setInterval(refresh, 1000);
        };
        LineMarker.prototype.updateFromData = wrapper;

        const document = window.document;
        const useSettingsSection = typeof app.registerSettingsSection === "function";
        const panel = document.createElement(useSettingsSection ? "div" : "details");
        panel.id = "bluemap-breadcrumbs-viewer";
        panel.hidden = true;
        if (!useSettingsSection) {
            const summary = document.createElement("summary");
            summary.textContent = "Breadcrumbs";
            panel.append(summary);
        }
        const control = document.createElement("div");
        control.className = "slider";
        const label = document.createElement("div");
        label.className = "label";
        label.textContent = "Show history: ";
        const value = document.createElement("span");
        value.className = "value";
        label.append(value);
        control.append(label);
        const track = document.createElement("label");
        const slider = document.createElement("input");
        slider.type = "range";
        slider.min = "1";
        slider.step = "1";
        slider.setAttribute("aria-label", "Show history");
        slider.setAttribute("aria-describedby", "bluemap-breadcrumbs-note");
        track.append(slider);
        control.append(track);
        panel.append(control);
        const note = document.createElement("p");
        note.id = "bluemap-breadcrumbs-note";
        note.textContent = "Display only. The server controls what is collected and retained.";
        panel.append(note);
        const unregisterSection = useSettingsSection ? app.registerSettingsSection("bluemap-breadcrumbs", {
            title: "Breadcrumbs", element: panel, reset
        }) : undefined;
        if (!useSettingsSection) (document.getElementById("app") || document.body).append(panel);

        function reset() {
            seconds = 0;
            try { storage?.removeItem(STORAGE_KEY); } catch (_) { /* session-only */ }
            refresh();
        }

        function refresh() {
            const set = currentSet();
            if (set !== watchedSet) {
                watchedSet?.removeEventListener?.("removed", refresh);
                watchedSet = set;
                watchedSet?.addEventListener?.("removed", refresh);
            }
            panel.hidden = !set;
            if (!set || set.markers.size === 0) {
                window.clearInterval(timer);
                timer = undefined;
            }
            if (!set) return;
            let cap = Infinity;
            for (const marker of set.markers.values()) {
                const data = filter.original(marker) || marker._markerData;
                if (validHistory(data)) cap = Math.min(cap, data.breadcrumbs.retentionSeconds);
            }
            currentCap = cap;
            for (const marker of set.markers.values()) {
                const data = filter.original(marker) || marker._markerData;
                if (validHistory(data)) wrapper.call(marker, data);
            }
            slider.disabled = !Number.isFinite(cap);
            if (slider.disabled) {
                value.textContent = "Awaiting trail data";
                slider.removeAttribute("aria-valuetext");
            } else {
                const shown = Math.min(seconds > 0 ? seconds : cap, cap);
                slider.max = String(cap);
                slider.value = String(shown);
                value.textContent = shown === cap ? `All (${cap} sec)`
                    : shown % 60 === 0 ? `${shown / 60} min` : `${shown} sec`;
                slider.setAttribute("aria-valuetext", shown === cap
                    ? `All (${cap} sec)` : `${shown} seconds`);
            }
            app.mapViewer.redraw();
        }
        slider.addEventListener("keydown", event => {
            // BlueMap's map controls cancel native range navigation at the window.
            if (event.key.startsWith("Arrow") || ["Home", "End", "PageUp", "PageDown"].includes(event.key)) {
                event.stopPropagation();
            }
        });
        slider.addEventListener("input", () => {
            const selected = Number(slider.value);
            seconds = Number.isFinite(selected) && selected > 0 && selected < currentCap ? selected : 0;
            refresh();
        });
        slider.addEventListener("change", () => {
            try { storage?.setItem(STORAGE_KEY, String(seconds)); } catch (_) { /* session-only */ }
        });
        app.events?.addEventListener("bluemapMapChanged", refresh);
        // BlueMap may have received a newer frame while the viewer was detached.
        for (const marker of currentSet()?.markers.values() || []) {
            if (frames.has(marker)) filter.apply(marker, marker._markerData);
        }
        refresh();
        window.bluemapBreadcrumbsViewer = {
            dispose() {
                if (disposed) return frames;
                disposed = true;
                window.clearInterval(timer);
                app.events?.removeEventListener("bluemapMapChanged", refresh);
                watchedSet?.removeEventListener?.("removed", refresh);
                unregisterSection?.();
                for (const marker of currentSet()?.markers.values() || []) {
                    const data = filter.original(marker);
                    if (data) { original.call(marker, data); marker.line.visible = true; }
                }
                if (LineMarker.prototype.updateFromData === wrapper) LineMarker.prototype.updateFromData = original;
                panel.remove();
                return frames;
            }
        };
    }

    if (typeof module !== "undefined" && module.exports) {
        module.exports = {validHistory, createHistoryFilter, readPreference, install};
    } else {
        install(window);
    }
})();
