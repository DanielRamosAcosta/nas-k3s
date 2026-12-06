local beets = import 'media/beets/beets.libsonnet';
local grimmory = import 'media/grimmory/grimmory.libsonnet';
local immichExporter = import 'media/immich/immich-exporter.libsonnet';
local immich = import 'media/immich/immich.libsonnet';
local invidious = import 'media/invidious/invidious.libsonnet';
local jellyfin = import 'media/jellyfin/jellyfin.libsonnet';
local navidrome = import 'media/navidrome/navidrome.libsonnet';
local seerr = import 'media/seerr/seerr.libsonnet';
local sftpgo = import 'media/sftpgo/sftpgo.libsonnet';
local u = import 'utils.libsonnet';

u.Environment({
  beets: beets.new(),
  immich: {
    immich: immich.new(),
    immichExporter: immichExporter.new(),
  },
  navidrome: navidrome.new(),
  seerr: seerr.new(),
  sftpgo: sftpgo.new(),
  grimmory: grimmory.new(),
  jellyfin: jellyfin.new(),
  invidious: invidious.new(),
})
