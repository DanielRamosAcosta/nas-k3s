package namespaces.system.crowdsec

import namespaces.databases.DatabaseLogin

internal fun crowdsecConfig(database: DatabaseLogin, passwordVariable: String) =
    CrowdsecConfig(
        api =
            Api(
                ApiServer(
                    AutoRegistration(
                        enabled = true,
                        // The chart passes `registrationToken` of the LAPI secret as this variable.
                        token = crowdsecEnv("REGISTRATION_TOKEN"),
                        allowedRanges =
                            listOf("127.0.0.1/32", "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16"),
                    )
                )
            ),
        dbConfig =
            DbConfig(
                type = "postgresql",
                user = database.username,
                password = crowdsecEnv(passwordVariable),
                dbName = database.name,
                host = database.host,
                port = database.port,
                sslmode = "disable",
                // Every new agent pod and every new Traefik pod IP registers a new machine or
                // bouncer; without this the old ones pile up forever.
                flush =
                    Flush(
                        agentsAutodelete = AgentsAutodelete(loginPassword = "7d"),
                        bouncersAutodelete = BouncersAutodelete(apiKey = "7d"),
                    ),
            ),
    )

/** Expanded by CrowdSec when it loads its configuration, so the value stays out of the file. */
private fun crowdsecEnv(variable: String) = "\${$variable}"
