IMAGE     := ghcr.io/tahinpekmez/notebook
CLUSTER   := notebook
HTTP_PORT ?= 8080
DURATION  ?= 60s
NAMESPACE := notebook

# Projeye özel kubeconfig: komutlar ~/.kube/config'teki başka bir cluster'a asla gitmez.
KUBECONFIG_FILE := .kube/config
KUBECTL := kubectl --kubeconfig $(KUBECONFIG_FILE) --context k3d-$(CLUSTER)
HELM    := helm --kubeconfig $(KUBECONFIG_FILE) --kube-context k3d-$(CLUSTER)

# Şifreyi açan private key. Bilerek repo klasörünün dışında durur.
SEALING_KEY_DIR ?= ../sealing-key
SEALED_SECRET   := charts/postgres/templates/sealed-secret.yaml
SEALED_SECRETS_CHART_VERSION := 2.22.0
# Argo CD 3.6.7
ARGOCD_CHART_VERSION := 10.20.13

# curl ve oha için localhost yerine 127.0.0.1: port yalnızca IPv4'te açık.
APP_URL    := http://127.0.0.1:$(HTTP_PORT)
ARGOCD_URL := http://argocd.localhost:$(HTTP_PORT)
WAIT_FOR := curl -fsS -o /dev/null --max-time 5 --retry 90 --retry-delay 2 --retry-all-errors
# Kapanan eski pod preStop yüzünden 5 sn daha cevap verir; sürümü ondan sonra sor.
SHOW_VERSION = sleep 7; echo "Çalışan sürüm: $$(curl -fsS $(APP_URL)/version)"

.DEFAULT_GOAL := help
.PHONY: help test build image compose-up compose-down seal check-seal template cluster pull \
	sealed-secrets database argocd app up status load kill-pod logs down

help: ## Komutları listele
	@awk -F ':.*## ' '/^[a-z-]+:.*## /{printf "  %-15s %s\n", $$1, $$2}' $(MAKEFILE_LIST)

.env:
	@printf 'POSTGRES_PASSWORD=%s\n' "$$(openssl rand -hex 16)" > .env
	@chmod 600 .env
	@echo ".env oluşturuldu"

test: ## Testleri çalıştır
	mvn -B test

build: ## Jar'ı üret ve katmanlarına ayır
	mvn -B clean package
	java -Djarmode=tools -jar target/notebook.jar extract --layers --destination target/extracted

image: build ## Docker image'ını local deneme için üret; cluster'dakini CI üretir
	docker build -t $(IMAGE):local .

compose-up: .env image ## Cluster olmadan, docker compose ile çalıştır (localhost:8081)
	docker compose up -d --wait
	@$(WAIT_FOR) http://127.0.0.1:8081/actuator/health/readiness
	@echo "Hazır: http://127.0.0.1:8081/version"

compose-down: ## docker compose ortamını verisiyle birlikte sil
	docker compose down -v

$(SEALING_KEY_DIR)/tls.key:
	@mkdir -p $(SEALING_KEY_DIR) && chmod 700 $(SEALING_KEY_DIR)
	@umask 077 && openssl req -x509 -newkey rsa:4096 -nodes -days 3650 -subj "/CN=sealed-secret/O=sealed-secret" \
		-keyout $(SEALING_KEY_DIR)/tls.key -out $(SEALING_KEY_DIR)/tls.crt 2>/dev/null
	@echo "Key çifti oluşturuldu: $(SEALING_KEY_DIR)"

# .env veya key değişirse sırasıyla: make down, make seal, make up.
# Çalışan veritabanı eski şifresini, çalışan controller da eski key'i kullanmaya devam eder.
seal: .env $(SEALING_KEY_DIR)/tls.key ## DB şifresini şifrele ve chart'a yaz
	@. ./.env && printf 'apiVersion: v1\nkind: Secret\nmetadata:\n  name: postgres\n  namespace: %s\nstringData:\n  password: "%s"\n' \
		"$(NAMESPACE)" "$$POSTGRES_PASSWORD" \
		| kubeseal --cert $(SEALING_KEY_DIR)/tls.crt --format yaml --sealed-secret-file $(SEALED_SECRET)
	@echo "Şifreli dosya yazıldı: $(SEALED_SECRET)"

check-seal:
	@kubeseal --recovery-unseal --recovery-private-key $(SEALING_KEY_DIR)/tls.key < $(SEALED_SECRET) > /dev/null \
		|| { echo "Şifreli dosya yok veya $(SEALING_KEY_DIR) içindeki key ile açılmıyor. Önce: make seal"; exit 1; }

template: ## Helm'in üreteceği YAML'ı cluster'a dokunmadan göster
	@helm template notebook charts/notebook --namespace $(NAMESPACE)

cluster: ## Local k3d cluster'ını kur
	k3d cluster list $(CLUSTER) >/dev/null 2>&1 || k3d cluster create $(CLUSTER) --agents 2 -p "127.0.0.1:$(HTTP_PORT):80@loadbalancer" \
		--kubeconfig-update-default=false --kubeconfig-switch-context=false --wait
	@mkdir -p .kube
	k3d kubeconfig get $(CLUSTER) > $(KUBECONFIG_FILE)
	@chmod 600 $(KUBECONFIG_FILE)

# Deploy sırasında yalnızca değişen katmanlar insin. Yoksa yavaş internette sağlıklı sürüm de
# 60 saniyelik progressDeadlineSeconds'ı aşıp kısa süre Degraded görünebilir.
pull: ## Uygulamanın image'ını bütün node'lara önceden indir
	@tag=$$(awk '$$1 == "tag:" { gsub(/"/, "", $$2); print $$2 }' charts/notebook/values.yaml); \
	for node in server-0 agent-0 agent-1; do \
		echo "$$node: $(IMAGE):$$tag"; \
		docker exec k3d-$(CLUSTER)-$$node crictl pull $(IMAGE):$$tag || exit 1; \
	done

# Key, controller'dan önce yüklenir. Controller açılırken hazır key bulursa onu kullanır;
# bu sayede cluster silinip kurulsa da aynı şifreli dosya açılır.
sealed-secrets: ## Private key'i ve Sealed Secrets controller'ını kur
	@$(KUBECTL) -n kube-system create secret tls sealing-key --cert=$(SEALING_KEY_DIR)/tls.crt --key=$(SEALING_KEY_DIR)/tls.key \
		--dry-run=client -o yaml | $(KUBECTL) apply -f -
	$(KUBECTL) -n kube-system label secret sealing-key sealedsecrets.bitnami.com/sealed-secrets-key=active --overwrite
	$(HELM) upgrade --install sealed-secrets sealed-secrets --repo https://bitnami.github.io/sealed-secrets \
		--version $(SEALED_SECRETS_CHART_VERSION) --namespace kube-system --wait --timeout 3m

database: ## PostgreSQL'i ve şifreli Secret'ı kur
	$(HELM) upgrade --install postgres charts/postgres --namespace $(NAMESPACE) --create-namespace --wait --timeout 3m

# legacy: Helm 4'ün yeni bekleme yöntemi, bu paketin tamamlanınca silinen Job'ında takılabiliyor (helm #31786).
argocd: ## Argo CD'yi kur
	$(HELM) upgrade --install argocd argo-cd --repo https://argoproj.github.io/argo-helm \
		--version $(ARGOCD_CHART_VERSION) --namespace argocd --create-namespace --values argocd/values.yaml --wait=legacy --timeout 5m
	@echo "Argo CD arayüzü: $(ARGOCD_URL)"

app: ## Uygulamayı Argo CD'ye tanıt; kurulumu Argo CD, GitHub'daki main'den yapar
	$(KUBECTL) apply -f argocd/notebook.yaml
	$(KUBECTL) -n argocd wait application/notebook --for=jsonpath='{.status.sync.status}'=Synced --timeout=3m
	$(KUBECTL) -n argocd wait application/notebook --for=jsonpath='{.status.health.status}'=Healthy --timeout=5m
	@$(WAIT_FOR) $(APP_URL)/version
	@$(SHOW_VERSION)

up: check-seal cluster pull sealed-secrets database argocd app ## Her şeyi sıfırdan kur
	@echo "Uygulama: $(APP_URL)/version"
	@echo "Argo CD:  $(ARGOCD_URL)"

status: ## Argo CD'nin gördüğü durumu ve pod'ları göster
	$(KUBECTL) -n argocd get application notebook
	$(KUBECTL) -n $(NAMESPACE) get pods -o wide

load: ## Yük bas (varsayılan 60 saniye): make load DURATION=3m
	oha -z $(DURATION) -c 20 -q 200 -w $(APP_URL)/notes

kill-pod: ## Uygulama pod'larından birini sil
	$(KUBECTL) -n $(NAMESPACE) delete --wait=false \
		$$($(KUBECTL) -n $(NAMESPACE) get pods -l app=notebook -o name | head -n 1)

logs: ## Uygulama loglarını izle
	$(KUBECTL) -n $(NAMESPACE) logs -l app=notebook -f --prefix

down: ## Cluster'ı verisiyle birlikte sil
	KUBECONFIG=$(CURDIR)/$(KUBECONFIG_FILE) k3d cluster delete $(CLUSTER)
	rm -f $(KUBECONFIG_FILE)
