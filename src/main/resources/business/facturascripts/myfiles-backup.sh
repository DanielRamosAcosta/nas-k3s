rsync -a --delete \
  --exclude='Cache/' \
  --exclude='Tmp/' \
  --exclude='routes.json' \
  --exclude='.snapshots/' \
  /mnt/source/ /mnt/dest/
