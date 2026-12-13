// Webpack loader for Skiko's skiko.mjs. Rewrites every lazy wrapper
//
//   (...a) => (X = loadedWasm._["X"])(...a)
//
// so its call sits inside try/return. A return inside try is never a tail call.
//
// Why: Safari 27.2 (iOS/iPadOS 27.2.x) has a JIT bug (https://bugs.webkit.org/show_bug.cgi?id=329421,
// Compose Multiplatform CMP-10986). Once the caller is optimized, a strict-mode tail call from JS
// into a wasm export turns f32/f64 arguments of 0 or 1 into NaN. Skiko routes every Skia call
// through such a wrapper, so Compose lays out and draws with NaN sizes: the screen stays empty,
// without any error. In TabMates the page stayed blank on load, and "Continue as guest" left only
// the background color.
//
// Remove this loader and webpack.config.d/skiko-no-tail-call.js once Safari ships the fix, or
// once Skiko stops emitting tail-call wrappers.
const WRAPPER = /\(\.\.\.a\) => \((\w+) = loadedWasm\._\["\1"\]\)\(\.\.\.a\)/g;

module.exports = function skikoNoTailCall(source) {
    let count = 0;
    const patched = source.replace(WRAPPER, (match, name) => {
        count++;
        return `(...a) => { try { return (${name} = loadedWasm._["${name}"])(...a); } catch (e) { throw e; } }`;
    });
    if (count === 0) {
        // Skiko changed the wrapper shape: check whether the Safari 27.2 workaround is still needed.
        throw new Error("skiko-no-tail-call: no Skiko wrapper found in " + this.resourcePath);
    }
    return patched;
};
