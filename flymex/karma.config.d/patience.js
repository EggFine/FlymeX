// Skia draws without a graphics card here, and a drag through many frames takes longer than the two seconds of Mocha.
config.set({
    client: { mocha: { timeout: 60000 } },
    pingTimeout: 60000,
    browserDisconnectTimeout: 60000,
    browserNoActivityTimeout: 120000,
})
