import namespaces.arr.bazarr.Bazarr
import namespaces.arr.cleanuparr.Cleanuparr
import namespaces.arr.deluge.Deluge
import namespaces.arr.jdownloader.JDownloader
import namespaces.arr.laligaproxy.LaligaProxy
import namespaces.arr.lidarr.Lidarr
import namespaces.arr.norznab.Norznab
import namespaces.arr.prowlarr.Prowlarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.recyclarr.Recyclarr
import namespaces.arr.slskd.Slskd
import namespaces.arr.sonarr.Sonarr
import namespaces.auth.authelia.Authelia
import namespaces.business.facturascripts.FacturaScripts
import namespaces.business.securo.Securo
import namespaces.business.wger.Wger
import namespaces.communications.matrix.Matrix
import namespaces.databases.couchdb.CouchDb
import namespaces.databases.mariadb.MariaDb
import namespaces.databases.postgres.Postgres
import namespaces.databases.sqlite.Sqlite
import namespaces.databases.valkey.Valkey
import namespaces.games.minecraft.Minecraft
import namespaces.media.beets.Beets
import namespaces.media.grimmory.Grimmory
import namespaces.media.immich.Immich
import namespaces.media.invidious.Invidious
import namespaces.media.jellyfin.Jellyfin
import namespaces.media.navidrome.Navidrome
import namespaces.media.seerr.Seerr
import namespaces.media.sftpgo.Sftpgo
import namespaces.monitoring.alloy.Alloy
import namespaces.monitoring.blackboxexporter.BlackboxExporter
import namespaces.monitoring.grafana.Grafana
import namespaces.monitoring.kubestatemetrics.KubeStateMetrics
import namespaces.monitoring.loki.Loki
import namespaces.monitoring.nodeexporter.NodeExporter
import namespaces.monitoring.nutexporter.NutExporter
import namespaces.monitoring.scraparr.Scraparr
import namespaces.monitoring.smartctlexporter.SmartctlExporter
import namespaces.monitoring.victoriametrics.VictoriaMetrics
import namespaces.system.argocd.ArgoCd
import namespaces.system.cloudflare.Cloudflare
import namespaces.system.crowdsec.Crowdsec
import namespaces.system.externaldns.ExternalDns
import namespaces.system.genericdeviceplugin.GenericDevicePlugin
import namespaces.system.gluetun.Gluetun
import namespaces.system.reloader.Reloader
import namespaces.system.sealedsecrets.SealedSecrets
import namespaces.system.smtprelay.SmtpRelay
import namespaces.system.traefik.Traefik
import platform.Nas

fun main() =
    Nas(
        // Cluster plumbing.
        SealedSecrets,
        Reloader,
        Cloudflare,
        ExternalDns,
        GenericDevicePlugin,
        // Databases.
        Postgres,
        MariaDb,
        Valkey,
        CouchDb,
        Sqlite,
        // Shared services: mail, logs, the edge, the VPN, the login and the deployments.
        SmtpRelay,
        Loki,
        Alloy,
        Crowdsec,
        Traefik,
        Gluetun,
        Authelia,
        ArgoCd,
        // Media.
        Seerr,
        Sftpgo,
        Jellyfin,
        Grimmory,
        Immich,
        Invidious,
        Navidrome,
        Beets,
        // The *arr apps.
        Radarr,
        Recyclarr,
        Sonarr,
        Lidarr,
        Prowlarr,
        Bazarr,
        Cleanuparr,
        Deluge,
        JDownloader,
        Slskd,
        LaligaProxy,
        Norznab,
        // Business, communications and games.
        FacturaScripts,
        Wger,
        Securo,
        Matrix,
        Minecraft,
        // Monitoring.
        NodeExporter,
        SmartctlExporter,
        NutExporter,
        BlackboxExporter,
        KubeStateMetrics,
        VictoriaMetrics,
        Grafana,
        Scraparr,
    )
