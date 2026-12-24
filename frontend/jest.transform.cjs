const { transformSync } = require("esbuild");

module.exports = {
  process(source, filename) {
    return transformSync(source, {
      loader: filename.endsWith(".jsx") ? "jsx" : "js",
      format: "cjs",
      jsx: "automatic",
      sourcemap: "inline",
      sourcefile: filename,
    });
  },
};