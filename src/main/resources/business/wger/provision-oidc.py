import os
from allauth.socialaccount.models import SocialApp
from django.contrib.sites.models import Site
from django.contrib.auth import get_user_model
U = get_user_model()
app, _ = SocialApp.objects.update_or_create(
    provider='openid_connect', provider_id='authelia',
    defaults=dict(name='Authelia',
                  client_id=os.environ['OIDC_CLIENT_ID'],
                  secret=os.environ['OIDC_CLIENT_SECRET'],
                  settings={'server_url': os.environ['OIDC_SERVER_URL']}))
app.sites.add(Site.objects.get(id=1))
for u in U.objects.all():
    if u.has_usable_password():
        u.set_unusable_password()
        u.save(update_fields=['password'])
admin_username = os.environ.get('OIDC_ADMIN_USERNAME')
if admin_username:
    admin = U.objects.filter(username=admin_username).first()
    if admin and not (admin.is_superuser and admin.is_staff):
        admin.is_superuser = True
        admin.is_staff = True
        admin.save(update_fields=['is_superuser', 'is_staff'])
