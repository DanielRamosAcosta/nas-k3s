package namespaces.system.smtprelay

import dsl.sealedsecrets.SealedKey
import platform.DOMAIN

internal const val SMTP_PORT = 587
internal const val METRICS_PORT = 9749
internal const val QUEUE_DIR = "/var/lib/maddy"

/**
 * Takes mail from the cluster without TLS nor credentials, queues it on disk and hands it to
 * Mailgun, always over TLS. 25 tries keep a message for about three days, to outlast its limits.
 */
internal fun maddyConfig(password: SealedKey) =
    """
    state_dir $QUEUE_DIR
    hostname smtp-relay
    tls off

    openmetrics tcp://0.0.0.0:$METRICS_PORT { }

    smtp tcp://0.0.0.0:$SMTP_PORT {
        max_message_size 25M
        source $DOMAIN $MAIL_DOMAIN {
            deliver_to &mailgun_queue
        }
        default_source {
            reject 501 5.1.8 "Sender domain not allowed"
        }
    }

    target.queue mailgun_queue {
        target &mailgun
        max_tries 25
    }

    target.smtp mailgun {
        targets tcp://smtp.eu.mailgun.org:587
        auth plain $NAS_ADDRESS {env:${password.key}}
    }
    """
        .trimIndent() + "\n"
