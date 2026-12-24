module.exports = {
  testEnvironment: "node",
  transform: {
    "^.+\\.[jt]sx?$": "<rootDir>/jest.transform.cjs",
  },
  coverageProvider: "v8",
  collectCoverageFrom: [
    "src/**/*.{js,jsx}",
    "!src/**/*.test.{js,jsx}",
  ],
};