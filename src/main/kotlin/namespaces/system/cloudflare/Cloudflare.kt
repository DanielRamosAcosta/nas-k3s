package namespaces.system.cloudflare

import dsl.RootScope
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.App
import platform.Namespace
import platform.PublicHost
import platform.Variables

/** Keeps the NAS's DNS record pointing at its current public IP, behind Cloudflare's proxy. */
context(_: RootScope)
fun Cloudflare(ddnsImage: String) =
    App("cloudflare", Namespace.SYSTEM) {
      Deployment("ddns") {
        Container(ddnsImage) {
          Env {
            Variables("DOMAINS" to PublicHost("nas").name, "PROXIED" to true)
            SealedSecret(CloudflareDdnsSecret.entries)
          }
        }
      }
    }
