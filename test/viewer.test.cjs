const test = require('node:test');
const assert = require('node:assert/strict');
const {validHistory, createHistoryFilter, readPreference, install} = require('../src/main/resources/web/viewer.js');
const data = (frame = 1, ages = [59000, 29000, 0], retentionSeconds = 60, epoch = 'boot-a') => ({
    type: 'line', label: 'player', line: ages.map((_, x) => ({x, y: 64, z: 0})),
    breadcrumbs: {schema: 1, epoch, frame, retentionSeconds, agesMillis: ages}
});

test('default uses full server window; shorter preference never extends retention', () => {
    let seconds = 0;
    const f = createHistoryFilter(() => seconds, () => 0), marker = {};
    assert.equal(f.apply(marker, data()).data.line.length, 3);
    seconds = 30;
    assert.deepEqual(f.apply(marker, data()).data.line.map(p => p.x), [1, 2]);
    seconds = 999999;
    assert.equal(f.apply(marker, data()).data.line.length, 3);
});
test('same frames age, cannot reset expiration, and one point hides the line', () => {
    let now = 0;
    const f = createHistoryFilter(() => 0, () => now), marker = {};
    f.apply(marker, data());
    now = 2000;
    assert.deepEqual(f.apply(marker, data()).data.line.map(p => p.x), [1, 2]);
    now = 31000;
    assert.equal(f.apply(marker, data()).visible, false);
    now = 61000;
    assert.equal(f.apply(marker, data()).visible, false);
});
test('A -> B -> A replay cannot restore old points or reset the latest anchor', () => {
    let now = 0;
    const f = createHistoryFilter(() => 0, () => now), marker = {};
    f.apply(marker, data(1));
    now = 10000;
    f.apply(marker, data(2, [40000, 10000]));
    now = 40000;
    const replay = f.apply(marker, data(1));
    assert.equal(f.original(marker).breadcrumbs.frame, 2);
    assert.equal(replay.visible, false);
});
test('old epoch replay stays rejected after a plugin restart', () => {
    let now = 0;
    const f = createHistoryFilter(() => 0, () => now), marker = {};
    f.apply(marker, data(9));
    now = 1000;
    f.apply(marker, data(1, [1000, 0], 60, 'boot-b'));
    now = 62000;
    assert.equal(f.apply(marker, data(10)).visible, false);
    assert.equal(f.original(marker).breadcrumbs.epoch, 'boot-b');
});
test('new lower server cap immediately limits retained points', () => {
    const f = createHistoryFilter(() => 3600, () => 0), marker = {};
    assert.equal(f.apply(marker, data(1, [3500000, 50000, 0], 3600)).data.line.length, 3);
    assert.equal(f.apply(marker, data(2, [50000, 20000, 0], 30)).data.line.length, 2);
});
test('independent markers and worlds cannot mix history frames', () => {
    let now = 0;
    const f = createHistoryFilter(() => 0, () => now), overworld = {}, nether = {};
    f.apply(overworld, data(5));
    now = 61000;
    assert.equal(f.apply(nether, data(1, [1000, 0])).visible, true);
    assert.equal(f.apply(overworld, data(5)).visible, false);
});
test('invalid/old metadata falls back to the normal line', () => {
    for (const change of [d => delete d.breadcrumbs, d => d.breadcrumbs.schema = 2,
        d => d.breadcrumbs.agesMillis.pop(), d => d.breadcrumbs.agesMillis[0] = NaN,
        d => d.breadcrumbs.retentionSeconds = -1, d => d.breadcrumbs.frame = Infinity]) {
        const d = data(); change(d);
        assert.equal(validHistory(d), false);
        assert.deepEqual(createHistoryFilter(() => 1, () => 0).apply({}, d), {data: d, visible: true});
    }
});
test('browser storage failure/invalid preference defaults safely', () => {
    assert.equal(readPreference({getItem() { throw Error('blocked'); }}), 0);
    for (const value of [null, '-3', 'NaN', 'Infinity']) assert.equal(readPreference({getItem: () => value}), 0);
    assert.equal(readPreference({getItem: () => '300'}), 300);
});

function browser(useCookies = true, preference = '60') {
    class Element {
        constructor(tag) { this.tag = tag; this.children = []; this.listeners = {}; this.hidden = false; }
        append(child) { this.children.push(child); child.parent = this; }
        replaceChildren() { this.children = []; }
        addEventListener(type, listener) { this.listeners[type] = listener; }
        remove() { this.parent.children.splice(this.parent.children.indexOf(this), 1); }
    }
    class LineMarker {
        constructor(raw, parent) { this.line = {visible: true}; this.parent = parent; this._markerData = raw; }
        updateFromData(raw) { this._markerData = raw; }
    }
    const appElement = new Element('div'), set = {data: {id: 'breadcrumbs'}, markers: new Map(), listeners: {},
        addEventListener(name, fn) { this.listeners[name] = fn; }, removeEventListener(name) { delete this.listeners[name]; }};
    const marker = new LineMarker(data(), set); set.markers.set('uuid', marker);
    const timers = new Map(); let nextTimer = 0, now = 0, reads = 0, writes = 0;
    const w = {BlueMap: {LineMarker}, performance: {now: () => now},
        bluemap: {settings: {useCookies}, mapViewer: {markers: {markerSets: new Map([['breadcrumbs', set]])}, redraw() {}}},
        document: {createElement: tag => new Element(tag), getElementById: () => appElement},
        setInterval(fn) { const id = ++nextTimer; timers.set(id, fn); return id; }, clearInterval(id) { timers.delete(id); }};
    Object.defineProperty(w, 'localStorage', {get() { reads++; return {getItem: () => preference, setItem() { writes++; }}; }});
    return {w, set, marker, timers, appElement, advance(time) { now = time; for (const fn of timers.values()) fn(); },
        get reads() { return reads; }, get writes() { return writes; },
        get panel() { return appElement.children[0]; }, get select() { return this.panel.children[1].children[0]; }};
}
test('UI respects useCookies=false and gives each viewer an independent preference', () => {
    const a = browser(false, '1'), b = browser(true, '30'); install(a.w); install(b.w);
    assert.equal(a.reads, 0); assert.equal(a.marker._markerData.line.length, 3);
    assert.equal(b.reads, 1); assert.equal(b.marker._markerData.line.length, 2);
    a.select.value = '30'; a.select.listeners.change();
    assert.equal(a.writes, 0); assert.equal(a.marker._markerData.line.length, 2);
});
test('unknown cap disables the selector; removing the marker set hides controls', () => {
    const b = browser(); b.set.markers.clear(); install(b.w);
    assert.equal(b.select.disabled, true); assert.equal(b.select.children[0].textContent, 'Awaiting trail data');
    assert.equal(b.timers.size, 0);
    b.w.bluemap.mapViewer.markers.markerSets.clear(); b.set.listeners.removed();
    assert.equal(b.panel.hidden, true);
});
test('one installation owns one timer/control; disposal restores full lines', () => {
    const b = browser(true, '30'); const original = b.w.BlueMap.LineMarker.prototype.updateFromData;
    install(b.w); install(b.w);
    assert.equal(b.timers.size, 1); assert.equal(b.appElement.children.length, 1);
    b.w.bluemapBreadcrumbsViewer.dispose();
    assert.equal(b.timers.size, 0); assert.equal(b.appElement.children.length, 0);
    assert.equal(b.w.BlueMap.LineMarker.prototype.updateFromData, original);
    assert.equal(b.marker._markerData.line.length, 3);
});
test('normal markers outside Breadcrumbs are untouched and lower caps update UI', () => {
    const b = browser(true, '3600'); install(b.w);
    const other = new b.w.BlueMap.LineMarker(data(), {data: {id: 'other'}});
    other.updateFromData(data()); assert.equal(other._markerData.line.length, 3);
    b.marker.updateFromData(data(2, [25000, 15000, 0], 20)); b.advance(0);
    assert.equal(b.select.value, '20'); assert.equal(b.marker._markerData.line.length, 2);
});

test('points expire exactly at the server or viewer boundary', () => {
    let now = 0;
    const f = createHistoryFilter(() => 0, () => now), marker = {};
    f.apply(marker, data(1, [1000, 0], 60));
    now = 59000;
    assert.equal(f.apply(marker, data(1, [1000, 0], 60)).visible, false);
});

test('mixed frames obey a lower server cap before either line is redrawn', () => {
    const b = browser(true, '0');
    b.marker._markerData = data(1, [3500000, 50000, 0], 3600);
    const second = new b.w.BlueMap.LineMarker(data(2, [50000, 0], 60), b.set);
    b.set.markers.set('other-player', second);
    install(b.w);
    assert.equal(b.marker._markerData.line.length, 2);
    assert.equal(b.select.value, '0');
});
test('marker-set visibility is never enabled by the addon', () => {
    const b = browser(); b.set.visible = false;
    install(b.w); b.advance(2000);
    assert.equal(b.set.visible, false);
});

test('oversized saved preference cannot reveal points beyond the server cap', () => {
    const f = createHistoryFilter(() => 999999, () => 0);
    assert.equal(f.apply({}, data(1, [61000, 59000, 0], 60)).data.line.length, 2);
});

test('idle empty history stops its timer and new metadata resumes it', () => {
    const b = browser(); install(b.w);
    b.set.markers.clear(); b.advance(1000);
    assert.equal(b.timers.size, 0);
    b.set.markers.set('uuid', b.marker);
    b.marker.updateFromData(data(2, [1000, 0]));
    assert.equal(b.timers.size, 1);
});
