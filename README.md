# notebook

[![CI](https://github.com/tahinpekmez/notebook/actions/workflows/ci.yml/badge.svg)](https://github.com/tahinpekmez/notebook/actions/workflows/ci.yml)

Not tutan küçük bir Spring Boot servisi. Asıl konu servis değil, commit'ten çalışan pod'a kadar olan yol: test, image, güvenlik taraması, Kubernetes, sürüm yükseltme ve geri alma.

## Endpoint'ler

| Endpoint | Ne yapar |
|---|---|
| `GET /` | Notları gösteren ve yeni not ekleyen web sayfası |
| `POST /notes` | Not ekler: `{"title": "...", "content": "..."}` |
| `GET /notes` | Son 50 notu listeler |
| `GET /notes/{id}` | Tek bir notu getirir |
| `GET /version` | Çalışan sürümü döner |

## Local'de çalıştırma

Gerekenler: Docker, kubectl, `k3d`, `helm`, `kubeseal`. Yük denemesi için ayrıca `oha`, uygulamayı kendin build etmek için Java 21 ve Maven.

```bash
make seal   # bir kez: veritabanı şifresini kendi key'inle şifrele
make up     # cluster'ı, Argo CD'yi ve uygulamayı kur
curl http://127.0.0.1:8080/version
```

Repodaki şifreli dosya yalnızca onu üreten key ile açılır. Bu yüzden repoyu klonladıysan önce `make seal` çalıştırman gerekir.

Diğer komutlar için `make help`.

## CI

[ci.yml](.github/workflows/ci.yml), `main`'e yapılan push'larda sırasıyla şunları yapar. Yalnızca `.md` dosyalarını, `charts/` veya `argocd/` klasörünü değiştiren push'larda çalışmaz, çünkü yeni image gerekmez.

1. **Test, build, scan:** Testleri çalıştırır, image'ı üretir, Grype ile tarar. Düzeltmesi yayınlanmış kritik bir açık varsa durur.
2. **Publish image:** Image'ı amd64 ve arm64 için GHCR'ye gönderir.
3. **Open deploy pull request:** `charts/notebook/values.yaml` içindeki sürüm numarasını değiştiren bir PR açar. Bekleyen bir deploy PR'ı varsa onu günceller. Image zaten test edildiği için bu PR'daki "Approve workflows to run" uyarısını onaylamak gerekmez.

Pull request'lerde yalnızca ilk job çalışır.

`main` korumalıdır: değişiklik yalnızca PR ile ve ilk job başarılıysa girer. Sürüm numarasının son hanesi CI'ın çalışma sayısıdır, bu yüzden numaralar atlayabilir.

Repo ayarları bir kez yapılır. İlki CI'ın PR açmasına izin verir, ikincisi [main-ruleset.json](.github/main-ruleset.json) kuralını uygular:

```bash
gh api -X PUT repos/tahinpekmez/notebook/actions/permissions/workflow -f default_workflow_permissions=read -F can_approve_pull_request_reviews=true
gh api -X POST repos/tahinpekmez/notebook/rulesets --input .github/main-ruleset.json
```

## Deploy

Uygulamayı cluster'a [Argo CD](argocd/notebook.yaml) kurar. `main`'deki `charts/notebook` klasörünü 30 saniyede bir kontrol eder ve cluster'ı oradaki hale getirir. Arayüz `http://argocd.localhost:8080` adresinde, giriş yapmadan ve yalnızca okuma yetkisiyle açılır.

- **Yeni sürüm:** Kod PR'ı merge edilince CI image'ı yayınlar ve deploy PR'ını açar. Cluster ancak deploy PR'ı da merge edilince değişir.
- **Geri alma:** Sorunlu sürümün deploy PR'ını GitHub'daki Revert düğmesiyle geri al ve açılan PR'ı merge et. Kod PR'ını geri almak ise yeni bir image ve yeni bir deploy PR'ı üretir.
- **Elle değişiklik:** Argo CD, cluster'da elle yapılan değişikliği Git'teki haline döndürür.

PostgreSQL ve Sealed Secrets bilerek Argo CD'nin dışında, `make up` onları Helm ile kurar. Uygulamayı geri almak veritabanına dokunmaz.

## Klasörler

| Klasör | İçinde ne var |
|---|---|
| `src/` | Uygulama ve testleri |
| `charts/notebook` | Uygulamanın Helm chart'ı |
| `charts/postgres` | Demo veritabanının Helm chart'ı |
| `argocd/` | Argo CD'nin kurulum ayarları ve uygulama tanımı |
| `.github/workflows` | CI |
