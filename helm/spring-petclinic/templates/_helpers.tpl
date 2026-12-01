{{/*
Chart name.
*/}}
{{- define "spring-petclinic.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Fully qualified app name. Used for release-scoped objects; per-service
Deployments/Services use fixed names required by the `docker` Spring profile.
*/}}
{{- define "spring-petclinic.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- $name := default .Chart.Name .Values.nameOverride }}
{{- if contains $name .Release.Name }}
{{- .Release.Name | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" }}
{{- end }}
{{- end }}
{{- end }}

{{- define "spring-petclinic.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Common labels. Usage: include "spring-petclinic.labels" (dict "ctx" $ "component" "config-server")
*/}}
{{- define "spring-petclinic.labels" -}}
helm.sh/chart: {{ include "spring-petclinic.chart" .ctx }}
{{ include "spring-petclinic.selectorLabels" . }}
app.kubernetes.io/version: {{ .ctx.Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .ctx.Release.Service }}
app.kubernetes.io/part-of: {{ include "spring-petclinic.name" .ctx }}
{{- end }}

{{/*
Selector labels. Usage: include "spring-petclinic.selectorLabels" (dict "ctx" $ "component" "config-server")
*/}}
{{- define "spring-petclinic.selectorLabels" -}}
app.kubernetes.io/name: {{ .component }}
app.kubernetes.io/instance: {{ .ctx.Release.Name }}
{{- end }}

{{- define "spring-petclinic.image" -}}
{{- printf "%s:%s" .repository (toString .tag) }}
{{- end }}

{{/*
initContainer that blocks until host:port accepts TCP connections. A Service only
gets endpoints once its pods are Ready, so this mirrors compose's
`depends_on: condition: service_healthy`.
Usage: include "spring-petclinic.waitFor" (dict "ctx" $ "name" "config-server" "port" 8888)
*/}}
{{- define "spring-petclinic.waitFor" -}}
- name: wait-for-{{ .name }}
  image: {{ include "spring-petclinic.image" .ctx.Values.global.waitImage }}
  imagePullPolicy: {{ .ctx.Values.global.waitImage.pullPolicy }}
  command:
    - sh
    - -c
    - |
      until nc -z -w 2 {{ .name }} {{ .port }}; do
        echo "waiting for {{ .name }}:{{ .port }}"
        sleep 3
      done
  resources:
    limits:
      memory: 32Mi
    requests:
      memory: 16Mi
      cpu: 10m
{{- end }}

{{- define "spring-petclinic.waitForConfigServer" -}}
{{ include "spring-petclinic.waitFor" (dict "ctx" . "name" "config-server" "port" .Values.configServer.service.port) }}
{{- end }}

{{- define "spring-petclinic.waitForDiscoveryServer" -}}
{{ include "spring-petclinic.waitFor" (dict "ctx" . "name" "discovery-server" "port" .Values.discoveryServer.service.port) }}
{{- end }}

{{/*
Shared wait initContainers for services that need both config-server and discovery-server.
*/}}
{{- define "spring-petclinic.waitForPlatform" -}}
{{ include "spring-petclinic.waitForConfigServer" . }}
{{ include "spring-petclinic.waitForDiscoveryServer" . }}
{{- end }}

{{/*
Startup/readiness/liveness probes: HTTP GET on .path, or TCP on the http port when .path is empty.
Usage: include "spring-petclinic.httpProbes" (dict "ctx" $ "path" "/actuator/health")
*/}}
{{- define "spring-petclinic.probeAction" -}}
{{- if .path }}
httpGet:
  path: {{ .path }}
  port: http
{{- else }}
tcpSocket:
  port: http
{{- end }}
{{- end }}

{{- define "spring-petclinic.httpProbes" -}}
{{- $action := include "spring-petclinic.probeAction" . | trim -}}
startupProbe:
  {{- $action | nindent 2 }}
  periodSeconds: {{ .ctx.Values.global.startupProbe.periodSeconds }}
  failureThreshold: {{ .ctx.Values.global.startupProbe.failureThreshold }}
readinessProbe:
  {{- $action | nindent 2 }}
  periodSeconds: 10
  timeoutSeconds: 5
  failureThreshold: 3
livenessProbe:
  {{- $action | nindent 2 }}
  periodSeconds: 20
  timeoutSeconds: 5
  failureThreshold: 3
{{- end }}

{{- define "spring-petclinic.podScheduling" -}}
{{- with .Values.global.imagePullSecrets }}
imagePullSecrets:
  {{- toYaml . | nindent 2 }}
{{- end }}
{{- with .Values.global.nodeSelector }}
nodeSelector:
  {{- toYaml . | nindent 2 }}
{{- end }}
{{- with .Values.global.affinity }}
affinity:
  {{- toYaml . | nindent 2 }}
{{- end }}
{{- with .Values.global.tolerations }}
tolerations:
  {{- toYaml . | nindent 2 }}
{{- end }}
{{- end }}

{{/*
ClusterIP (or other type) Service for a component.
Usage: include "spring-petclinic.service" (dict "ctx" $ "name" "config-server" "values" .Values.configServer)
*/}}
{{- define "spring-petclinic.service" -}}
apiVersion: v1
kind: Service
metadata:
  name: {{ .name }}
  labels:
    {{- include "spring-petclinic.labels" (dict "ctx" .ctx "component" .name) | nindent 4 }}
  {{- with .values.service.annotations }}
  annotations:
    {{- toYaml . | nindent 4 }}
  {{- end }}
spec:
  type: {{ .values.service.type | default "ClusterIP" }}
  selector:
    {{- include "spring-petclinic.selectorLabels" (dict "ctx" .ctx "component" .name) | nindent 4 }}
  ports:
    - name: http
      port: {{ .values.service.port }}
      targetPort: http
      protocol: TCP
{{- end }}

{{/*
Deployment for a Spring Boot service running with SPRING_PROFILES_ACTIVE (default `docker`).
Usage: include "spring-petclinic.springDeployment" (dict
         "ctx" $ "name" "customers-service" "values" .Values.customersService
         "wait" "platform"|"config"|"" "extraEnv" (list ...) "podAnnotations" (dict ...))
The container port equals service.port; the applications bind fixed ports
defined in their bundled/config-server configuration.
*/}}
{{- define "spring-petclinic.springDeployment" -}}
{{- $ctx := .ctx -}}
{{- $probePath := "/actuator/health" -}}
{{- if hasKey .values "probePath" }}{{ $probePath = .values.probePath }}{{ end -}}
apiVersion: apps/v1
kind: Deployment
metadata:
  name: {{ .name }}
  labels:
    {{- include "spring-petclinic.labels" (dict "ctx" $ctx "component" .name) | nindent 4 }}
spec:
  replicas: {{ .values.replicaCount }}
  selector:
    matchLabels:
      {{- include "spring-petclinic.selectorLabels" (dict "ctx" $ctx "component" .name) | nindent 6 }}
  template:
    metadata:
      labels:
        {{- include "spring-petclinic.labels" (dict "ctx" $ctx "component" .name) | nindent 8 }}
      {{- with merge (dict) (.podAnnotations | default dict) ($ctx.Values.global.podAnnotations | default dict) }}
      annotations:
        {{- toYaml . | nindent 8 }}
      {{- end }}
    spec:
      {{- with (include "spring-petclinic.podScheduling" $ctx | trim) }}
      {{- . | nindent 6 }}
      {{- end }}
      {{- if eq .wait "platform" }}
      initContainers:
        {{- include "spring-petclinic.waitForPlatform" $ctx | nindent 8 }}
      {{- else if eq .wait "config" }}
      initContainers:
        {{- include "spring-petclinic.waitForConfigServer" $ctx | nindent 8 }}
      {{- end }}
      containers:
        - name: {{ .name }}
          image: {{ include "spring-petclinic.image" .values.image }}
          imagePullPolicy: {{ .values.image.pullPolicy }}
          ports:
            - name: http
              containerPort: {{ .values.service.port }}
              protocol: TCP
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: {{ $ctx.Values.global.springProfilesActive | quote }}
            {{- with .extraEnv }}
            {{- toYaml . | nindent 12 }}
            {{- end }}
            {{- with .values.env }}
            {{- toYaml . | nindent 12 }}
            {{- end }}
          {{- include "spring-petclinic.httpProbes" (dict "ctx" $ctx "path" $probePath) | nindent 10 }}
          resources:
            {{- toYaml .values.resources | nindent 12 }}
{{- end }}

{{/*
Name of the Secret consumed by genai-service.
*/}}
{{- define "spring-petclinic.genaiSecretName" -}}
{{- .Values.genaiSecrets.existingSecret | default "genai-secrets" }}
{{- end }}
