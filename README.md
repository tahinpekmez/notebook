# notebook

[![CI](https://github.com/tahinpekmez/notebook/actions/workflows/ci.yml/badge.svg)](https://github.com/tahinpekmez/notebook/actions/workflows/ci.yml)

Not tutan küçük bir Spring Boot servisi. Asıl konu servis değil, commit'ten çalışan pod'a kadar olan yol: test, image, güvenlik taraması, Kubernetes, sürüm yükseltme ve geri alma.

## Endpoint'ler

| Endpoint | Ne yapar |
|---|---|
| `POST /notes` | Not ekler: `{"title": "...", "content": "..."}` |
| `GET /notes` | Son 100 notu listeler |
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
3. **Update chart version:** Yeni sürüm numarasını `charts/notebook/values.yaml` dosyasına commit'ler. Bu commit `main`'e eklendiği için bir sonraki push'tan önce `git pull --rebase` çalıştır.

Pull request'lerde yalnızca ilk job çalışır.

## Deploy

Uygulamayı cluster'a [Argo CD](argocd/notebook.yaml) kurar. `main`'deki `charts/notebook` klasörünü 30 saniyede bir kontrol eder ve cluster'ı oradaki hale getirir. Arayüz `http://argocd.localhost:8080` adresinde, giriş yapmadan ve yalnızca okuma yetkisiyle açılır.

- **Yeni sürüm:** Kodu `main`'e push et. CI sürüm numarasını değiştirir, Argo CD deploy eder.
- **Geri alma:** Sorunlu commit'i `git revert` ile geri al ve push et.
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
