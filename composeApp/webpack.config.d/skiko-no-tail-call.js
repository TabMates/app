;(function(config) {
  // Safari 27.2 workaround: see composeApp/webpack/skiko-no-tail-call.cjs.
  // This file is concatenated into build/wasm/packages/<module>/webpack.config.js, hence the
  // upward search for the loader.
  const fs = require('fs');
  const path = require('path');

  let loader = null;
  let dir = __dirname;
  for (let i = 0; i < 6 && !loader; i++) {
    const candidate = path.join(dir, 'composeApp', 'webpack', 'skiko-no-tail-call.cjs');
    if (fs.existsSync(candidate)) loader = candidate;
    dir = path.dirname(dir);
  }
  if (!loader) throw new Error('skiko-no-tail-call: loader not found above ' + __dirname);

  config.module = config.module || {};
  config.module.rules = config.module.rules || [];
  config.module.rules.push({ test: /[\\/]skiko\.mjs$/, use: [{ loader: loader }] });

  // Fail the build if minification turned any wrapper back into a tail call.
  const TAIL_CALL = /=>\((\w+)=loadedWasm\._\.\1\)\(\.\.\.\w+\)/;
  config.plugins = config.plugins || [];
  config.plugins.push({
    apply(compiler) {
      const { Compilation } = compiler.webpack;
      compiler.hooks.thisCompilation.tap('SkikoNoTailCallCheck', (compilation) => {
        compilation.hooks.processAssets.tap(
          { name: 'SkikoNoTailCallCheck', stage: Compilation.PROCESS_ASSETS_STAGE_REPORT },
          (assets) => {
            for (const name of Object.keys(assets)) {
              if (!name.endsWith('.js')) continue;
              const match = assets[name].source().toString().match(TAIL_CALL);
              if (match) {
                compilation.errors.push(new Error('skiko-no-tail-call: tail-call wrapper left in ' + name + ': ' + match[0]));
              }
            }
          },
        );
      });
    },
  });
})(config);
