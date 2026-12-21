if (config.devServer) {
    // Lets addresses such as /news work in the local dev server. Vercel does this with the rewrite in src/webMain/resources/vercel.json.
    config.devServer.historyApiFallback = true;
    // The proxy: run `npm run dev` in proxy/ first.
    config.devServer.proxy = [{ context: ['/api'], target: 'http://localhost:3000' }];
}
