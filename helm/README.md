# Helm chart: spring-petclinic

[`spring-petclinic/`](spring-petclinic) deploys the full stack from [`docker-compose.yml`](../docker-compose.yml) to Kubernetes:

| Component | Kubernetes Service | Port | Image |
|---|---|---|---|
| Config server | `config-server` | 8888 | `springcommunity/spring-petclinic-config-server` |
| Discovery server (Eureka) | `discovery-server` | 8761 | `springcommunity/spring-petclinic-discovery-server` |
| Customers service | `customers-service` | 8081 | `springcommunity/spring-petclinic-customers-service` |
| Visits service | `visits-service` | 8082 | `springcommunity/spring-petclinic-visits-service` |
| Vets service | `vets-service` | 8083 | `springcommunity/spring-petclinic-vets-service` |
| GenAI service | `genai-service` | 8084 | `springcommunity/spring-petclinic-genai-service` |
| API gateway (UI) | `api-gateway` | 8080 | `springcommunity/spring-petclinic-api-gateway` |
| Admin server | `admin-server` | 9090 | `springcommunity/spring-petclinic-admin-server` |
| Tracing server (Zipkin) | `tracing-server` | 9411 | `openzipkin/zipkin` |
| Prometheus | `prometheus-server` | 9090 | `prom/prometheus` |
| Grafana | `grafana-server` | 3000 | `grafana/grafana` |

All Spring services run with `SPRING_PROFILES_ACTIVE=docker`. That profile imports config from
`http://config-server:8888`, registers with Eureka at `discovery-server:8761` and sends traces to
`tracing-server:9411`, so the Service names above are fixed and not prefixed with the release name.
Install **one release per namespace**.

Startup order mirrors compose's `depends_on: condition: service_healthy`: discovery-server has an
initContainer that waits for `config-server:8888`; every other Spring service waits for both
`config-server:8888` and `discovery-server:8761`. A Service only gets endpoints once its pod passes the
readiness probe (`/actuator/health`; TCP for config-server, which has no Actuator), so the wait ends
when the dependency is healthy.

## Prerequisites

- Kubernetes 1.23+ and Helm 3.
- Roughly 6 GiB of allocatable memory for the default 11 pods (512Mi limit each).
- **Egress to github.com** from the cluster: config-server clones the external
  [spring-petclinic-microservices-config](https://github.com/spring-petclinic/spring-petclinic-microservices-config)
  repo on startup. Without it, config-server stays unready and nothing else starts.

## Install

```bash
helm install petclinic ./helm/spring-petclinic -n petclinic --create-namespace
```

With GenAI credentials (required for the genai-service chat feature). The published genai-service
image is built with the OpenAI starter, so it only reads `openaiApiKey`; the Azure values take effect
only with an image rebuilt with `spring-ai-starter-model-azure-openai`
(see `spring-petclinic-genai-service/pom.xml`) and `genaiService.image` pointed at it:

```bash
helm install petclinic ./helm/spring-petclinic -n petclinic --create-namespace \
  --set genaiSecrets.openaiApiKey="$OPENAI_API_KEY"

# or Azure OpenAI (custom genai-service image built with the Azure starter)
helm install petclinic ./helm/spring-petclinic -n petclinic --create-namespace \
  --set genaiService.image.repository=<your-registry>/spring-petclinic-genai-service \
  --set genaiSecrets.azureOpenaiKey="$AZURE_OPENAI_KEY" \
  --set genaiSecrets.azureOpenaiEndpoint="$AZURE_OPENAI_ENDPOINT"
```

The values are stored in a plain Kubernetes Secret named `genai-secrets`. For production, create the
Secret with [sealed-secrets](https://github.com/bitnami-labs/sealed-secrets) or
[External Secrets](https://external-secrets.io/) (keys `openai-api-key`, `azure-openai-key`,
`azure-openai-endpoint`) and reference it instead:

```bash
--set genaiSecrets.existingSecret=my-genai-secret
```

Watch startup (the first start takes a few minutes):

```bash
kubectl get pods -n petclinic -w
```

## Access

The api-gateway Service is `LoadBalancer` by default:

```bash
kubectl get svc api-gateway -n petclinic          # EXTERNAL-IP -> http://<ip>:8080
kubectl port-forward svc/api-gateway -n petclinic 8080:8080   # or port-forward
```

To use an Ingress instead:

```bash
helm upgrade --install petclinic ./helm/spring-petclinic -n petclinic \
  --set apiGateway.service.type=ClusterIP \
  --set ingress.enabled=true \
  --set ingress.className=nginx \
  --set ingress.host=petclinic.example.com
```

`helm status petclinic -n petclinic` prints port-forward commands for Eureka, the admin server, Zipkin,
Prometheus and Grafana.

## Dry run

```bash
helm lint ./helm/spring-petclinic
helm template petclinic ./helm/spring-petclinic -n petclinic
helm install petclinic ./helm/spring-petclinic -n petclinic --create-namespace --dry-run
```

## Configuration

See [`values.yaml`](spring-petclinic/values.yaml). Each component section has `enabled`, `replicaCount`,
`image.repository`, `image.tag`, `image.pullPolicy`, `service.port`, `resources` and `env`. Notes:

- Image tags default to `latest`, as in `docker-compose.yml`. No image is published for the source
  version `4.0.1`; pin a published tag (for example `4.1.2`) for repeatable installs.
- `service.port` is also the container port. The Spring services bind ports fixed by their own
  configuration, so changing `service.port` alone does not move the application port.
- Spring service probes use `/actuator/health`; override per service with `<section>.probePath`, or set
  it to `""` for TCP probes. config-server has no Actuator dependency, so it defaults to TCP probes
  (the same check as compose's `curl -I http://config-server:8888`).
- Disable components with e.g. `--set grafana.enabled=false --set genaiService.enabled=false`.
  config-server and discovery-server are required by every other Spring service.

## Limitations and follow-ups

- **Database:** the default profile uses in-memory HSQLDB, so data resets whenever a pod restarts and is
  not shared between replicas. The `mysql` profile would need a MySQL deployment (separate chart or
  subchart), which is out of scope.
- **Grafana:** the Prometheus datasource is provisioned, but the dashboards in
  [`docker/grafana/`](../docker/grafana) are not yet loaded (follow-up: ConfigMap + dashboard provider).
  Grafana uses the image's default `admin`/`admin` login; compose's anonymous-admin `grafana.ini` is not applied.
- Prometheus and Grafana use `emptyDir` storage.
