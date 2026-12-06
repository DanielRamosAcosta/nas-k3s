local delugeExporter = import 'arr/deluge/deluge-exporter.libsonnet';
local deluge = import 'arr/deluge/deluge.libsonnet';
local jdownloader = import 'arr/jdownloader/jdownloader.libsonnet';
local laligaProxy = import 'arr/laliga-proxy/laliga-proxy.libsonnet';
local lidarr = import 'arr/lidarr/lidarr.libsonnet';
local norznab = import 'arr/norznab/norznab.libsonnet';
local prowlarr = import 'arr/prowlarr/prowlarr.libsonnet';
local radarr = import 'arr/radarr/radarr.libsonnet';
local slskd = import 'arr/slskd/slskd.libsonnet';
local sonarr = import 'arr/sonarr/sonarr.libsonnet';
local torProxy = import 'arr/tor-proxy/tor-proxy.libsonnet';
local u = import 'utils.libsonnet';

u.Environment({
  sonarr: sonarr.new(),
  radarr: radarr.new(),
  prowlarr: prowlarr.new(),
  lidarr: lidarr.new(),
  slskd: slskd.new(),
  deluge: {
    deluge: deluge.new(),
    delugeExporter: delugeExporter.new(),
  },
  jdownloader: jdownloader.new(),
  norznab: norznab.new(),
  torProxy: torProxy.new(),
  laligaProxy: laligaProxy.new(),
})
