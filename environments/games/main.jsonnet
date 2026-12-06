local mcRouter = import 'games/mc-router/mc-router.libsonnet';
local minecraftBackup = import 'games/minecraft-backup/minecraft-backup.libsonnet';
local minecraftExporter = import 'games/minecraft/minecraft-exporter.libsonnet';
local minecraft = import 'games/minecraft/minecraft.libsonnet';
local squaremap = import 'games/squaremap/squaremap.libsonnet';
local u = import 'utils.libsonnet';

u.Environment({
  minecraft: {
    minecraft: minecraft.new(),
    mcRouter: mcRouter.new(),
    minecraftBackup: minecraftBackup.new(),
    minecraftExporter: minecraftExporter.new(),
    squaremap: squaremap.new(),
  },
})
