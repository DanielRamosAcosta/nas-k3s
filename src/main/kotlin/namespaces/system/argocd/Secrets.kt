package namespaces.system.argocd

import dsl.sealedsecrets.SealedKey

// Values sealed with kubeseal: ciphertext, safe to commit.

internal enum class ArgoCdServerSecret(override val key: String, override val ciphertext: String) :
    SealedKey {
  SERVER_SECRETKEY(
      "server.secretkey",
      "AgAr+sfvsxINZ/0n1TnwLiVbV9r2Lbba27YaCq8nI9cJPDHTsJKKOmAGHcODhXT61Qx+vwO7Izm72CdDoLpwjlejcgd1nXmEcMEFdt0J+rS1sXNkg48Vi3YrvshsnX8XW42O21zjIp5gn+/kp9X0qw6qu5X1CVC3XHFvcB5K/KxZrvP+659eufc1mAeVMot8zn+uHHJKPycAus75xlJVo0vl4sstch4kxJnfKSMQ91K2HXW28jBSA5Q2LgizV0MzSq2yJoafCrI9Ol3McExFJJIdue8ue2H4o2nSWJ7JXFIrcOh1j/LJ78lpsI3b2i8WMi9ik3DZ76XhrgvmBfE6r/DOapltiRaNCJx9Xte5tA5UgzNEgUs6ktnhPkdwDwgEqgsxYxPpPw0DXPHHvqV2LENwtUPwqA5N6j4vovkgHH2NooCvhcSPgNoawpEieiJ9YSyanSm28j94D8tmS1pvWsF7uIsbzB78tVwmSyBTBCxIU/A1WDtMee9harW9CdeRYUOeEaGUnRDn655fjloUR0sFV/LVt7yWqP1/6DNTwUOKnlZGT5GOaDBaMO+BZDvKEdEOhgve++DsnqWZ8ldvaZ9ihwarh210IQWaLfaNv37jtWap98etIQ3Zu+j5E+0JJe001Vc0mQNaFsQpUUINcYBnf3vDdrDo9Z1u7J9rYmRtUxJAKSBt71lwqJoEmbCvQfYWXMS1WQmTHKWmmgfXokCb+6SRNYTvEc9qMkOjIXcqlshyyLbctvMe7MucAg==",
  ),
}

/** Argo CD reads its Valkey user from a Secret too, though it is no secret. */
internal enum class ArgoCdValkeySecret(override val key: String, override val ciphertext: String) :
    SealedKey {
  USERNAME(
      "redis-username",
      "AgCcNcJF1TklWolH6O4DFdqbeFFauVkG1rxhOY5DjRLyNgd96vBZ2F4GqRoSboV5AE/gy5qyNntD1t1sRc9wtsbuW1egrQN7k/g9VWHObcQHUFGWuPNDDjMnpO3xV9/aOkvBfwbM3/oyXC/aJF1PXGj8yykkv9+MFYDxoUozNTcliuB0B7TcPYM+ZmIYzJd+feI77ZLEKtqBIlz0Mcp5va+Ho/F/RhuPLAzycy34BOgGYdg6CSFaqvp0+1wkzz9o32KiNhsS+Q1wnP521n5vdQX1m7GlDBg0rqPuO/xzkHQ69sWsMOsRLR8f4Klp5rzbVYtqlygUzbQ+iotOYrbW/VGBR0KaxI6SEazvD4G3rDEhAx8DtuGaf5ejQitImVomHyEqFpNmqTRRncBnis7QA7lBJ7fsPHgG7eu7aOkCmcik5ON3gE1kpzrGgH8272v1bQfVpNIyts3GOC1Nh72NL193KxHkFCzVlzO0tKRrh2Z9ZIXHrjBhj+fD1mxZ2VeDgeIFXE9TbrZtzimUKDxU6BIcMMvz4NnV50QS6vtJ+Pp+Q22fv48XTDy05L1g1kCj+uIqTkGjT2Pj/i5m+drBUriiXq8oAm5NMbBoBSp+dmqrU5L/ZXRsTpiDyR8KUuMKmzFCGi/ilEScaOpQwoj835YA6w7hc3sDJ2Cw3vG7akQ3dgzAVgPDTS2iX/l8ma8vwEOi0/ihgmg=",
  ),
}
