# Copy app source to webroot (same as official entrypoint)
if [ ! -f /var/www/html/.htaccess ]; then
  cp -r /usr/src/facturascripts/* /var/www/html/
  cp /var/www/html/htaccess-sample /var/www/html/.htaccess
  chmod -R o+w /var/www/html
fi
# Build Dinamic/ and routes.json the way AdminPlugins' "Reconstruir" does. Plugin routes
# (the OIDC plugin's /oidc/callback and its /login override) are only registered by
# Plugins::init(), which /deploy skips, so a routes.json built there drops them.
# Plugins::init() needs Dinamic/ to exist, so the first pass builds it without plugins.
cd /var/www/html
bootstrap='const FS_FOLDER = "/var/www/html"; require "vendor/autoload.php"; require "config.php"; FacturaScripts\Core\Kernel::init();'
php -r "$bootstrap"' FacturaScripts\Core\Plugins::deploy(true, true);'
php -r "$bootstrap"' FacturaScripts\Core\Plugins::init(); FacturaScripts\Core\Plugins::deploy(true, true);'
exec apache2-foreground
