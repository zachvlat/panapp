if (config.devServer) {
    // Lets addresses such as /news work in the local dev server. Vercel does this with a rewrite.
    config.devServer.historyApiFallback = true;
    // The proxy: run `npm run dev` in proxy/ first.
    config.devServer.proxy = [{ context: ['/api'], target: 'http://localhost:3000' }];
}
