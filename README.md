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

Gerekenler: Docker, Java 21, Maven, kubectl, `k3d`, `helm`, `kubeseal`. Yük denemesi için ayrıca `oha`.

```bash
make seal   # bir kez: veritabanı şifresini kendi key'inle şifrele
make up     # cluster'ı ve uygulamayı kur
curl http://127.0.0.1:8080/version
```

Repodaki şifreli dosya yalnızca onu üreten key ile açılır. Bu yüzden repoyu klonladıysan önce `make seal` çalıştırman gerekir.

Diğer komutlar için `make help`.

## CI

[ci.yml](.github/workflows/ci.yml), `main`'e yapılan push'larda sırasıyla şunları yapar. Yalnızca `.md` dosyalarını değiştiren push'larda çalışmaz.

1. **Test, build, scan:** Testleri çalıştırır, image'ı üretir, Grype ile tarar. Düzeltmesi yayınlanmış kritik bir açık varsa durur.
2. **Publish image:** Image'ı amd64 ve arm64 için GHCR'ye gönderir.
3. **Update chart version:** Yeni sürüm numarasını `charts/notebook/values.yaml` dosyasına commit'ler. Bu commit `main`'e eklendiği için bir sonraki push'tan önce `git pull --rebase` çalıştır.

Pull request'lerde yalnızca ilk job çalışır.

## Klasörler

| Klasör | İçinde ne var |
|---|---|
| `src/` | Uygulama ve testleri |
| `charts/notebook` | Uygulamanın Helm chart'ı |
| `charts/postgres` | Demo veritabanının Helm chart'ı |
| `.github/workflows` | CI |
