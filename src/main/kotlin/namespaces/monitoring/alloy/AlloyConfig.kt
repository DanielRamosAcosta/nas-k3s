package namespaces.monitoring.alloy

import dsl.networking.ServiceRef

/**
 * Alloy's pipeline, in its own configuration language: pod logs, the systemd journal and Samba's
 * logs (Samba runs on the host), labelled and pushed to [loki]. Reference:
 * https://grafana.com/docs/alloy/latest/reference/components/
 */
internal fun alloyConfig(loki: ServiceRef) =
    """
discovery.kubernetes "pods" {
	role = "pod"
}

discovery.relabel "pods" {
	targets = discovery.kubernetes.pods.targets

	rule {
		source_labels = ["__meta_kubernetes_pod_phase"]
		regex         = "Running"
		action        = "keep"
	}

	rule {
		source_labels = ["__meta_kubernetes_namespace"]
		target_label  = "namespace"
	}

	rule {
		source_labels = ["__meta_kubernetes_pod_name"]
		target_label  = "pod"
	}

	rule {
		source_labels = ["__meta_kubernetes_pod_container_name"]
		target_label  = "container"
	}

	rule {
		source_labels = ["__meta_kubernetes_pod_container_name"]
		target_label  = "service"
	}

	rule {
		source_labels = ["__meta_kubernetes_pod_uid", "__meta_kubernetes_pod_container_name"]
		separator     = "/"
		target_label  = "__path__"
		replacement   = "/host/var/log/pods/*$1/*.log"
	}

	rule {
		target_label = "source"
		replacement  = "kubernetes"
	}
}

loki.source.file "pods" {
	targets    = discovery.relabel.pods.output
	forward_to = [loki.process.pods.receiver]

	file_match {
		enabled = true
	}
}

loki.process "pods" {
	forward_to = [loki.write.default.receiver]

	stage.cri { }

	stage.regex {
		expression = `(?i)(?:level[=:"\ ]+|\[)(?P<level>trace|debug|info|warn(?:ing)?|error|fatal|critical|panic)`
	}

	stage.template {
		source   = "level"
		template = `{{ .Value | ToLower }}`
	}

	stage.template {
		source   = "level"
		template = `{{ if eq .Value "warning" }}warn{{ else }}{{ .Value }}{{ end }}`
	}

	stage.labels {
		values = {level = ""}
	}
}

loki.relabel "journal" {
	forward_to = []

	rule {
		source_labels = ["__journal_priority"]
		regex         = "[0-3]"
		target_label  = "level"
		replacement   = "error"
	}

	rule {
		source_labels = ["__journal_priority"]
		regex         = "4"
		target_label  = "level"
		replacement   = "warn"
	}

	rule {
		source_labels = ["__journal_priority"]
		regex         = "[56]"
		target_label  = "level"
		replacement   = "info"
	}

	rule {
		source_labels = ["__journal_priority"]
		regex         = "7"
		target_label  = "level"
		replacement   = "debug"
	}

	rule {
		source_labels = ["__journal__systemd_unit"]
		regex         = "([a-z0-9-]+)(@|\\.service)"
		target_label  = "service"
	}

	rule {
		target_label = "source"
		replacement  = "systemd"
	}
}

loki.source.journal "journal" {
	path          = "/host/var/log/journal"
	max_age       = "24h"
	labels        = {job = "systemd-journal"}
	relabel_rules = loki.relabel.journal.rules
	forward_to    = [loki.write.default.receiver]
}

loki.source.file "samba" {
	targets = [{
		__path__ = "/host/var/log/samba/log.*",
		job      = "samba",
		service  = "samba",
		source   = "file",
	}]
	forward_to = [loki.write.default.receiver]

	file_match {
		enabled = true
	}
}

loki.write "default" {
	endpoint {
		url                 = "${loki.clusterUrl()}/loki/api/v1/push"
		batch_wait          = "200ms"
		batch_size          = "128KiB"
		min_backoff_period  = "250ms"
		max_backoff_period  = "5s"
		max_backoff_retries = 20
	}
}
"""
        .trimIndent() + "\n"
