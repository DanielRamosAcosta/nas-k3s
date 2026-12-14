package namespaces.databases.couchdb

internal val couchDbConfig =
    CouchDbConfig(
        couchdb = CouchDbSettings(singleNode = true, maxDocumentSize = 50_000_000),
        chttpd = Chttpd(requireValidUser = true, enableCors = true),
        httpd = Httpd(wwwAuthenticate = """Basic realm="couchdb""""),
        // Obsidian LiveSync, from the desktop app, the mobile app and a local development build.
        cors =
            Cors(
                credentials = true,
                origins = listOf("app://obsidian.md", "capacitor://localhost", "http://localhost"),
                headers = listOf("accept", "authorization", "content-type", "origin", "referer"),
                methods = listOf("GET", "PUT", "POST", "HEAD", "DELETE"),
                maxAge = 3600,
            ),
    )
