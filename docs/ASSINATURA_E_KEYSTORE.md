# Guia de Assinatura, Keystore e Migração para a Google Play (MKlist)

> **POR QUE ISSO É CRÍTICO?**
> No Android, a chave de assinatura (Keystore) é a identidade criptográfica do **MKlist**.
> Todas as atualizações futuras — tanto pelo **GitHub Releases** quanto pela **Google Play** — precisam ser assinadas com a **mesma chave** e ter `versionCode` sempre crescente. Se você perder o arquivo `.jks`, nenhum usuário conseguirá atualizar por cima da versão instalada.

---

## 1. Gerar o Keystore definitivo (validade de ~27 anos)

Escolha uma pasta **FORA** do repositório Git (por exemplo `C:\Users\AlissonJr\MKList-Keys\`).
No PowerShell, rode o comando abaixo usando o `keytool` embutido no Android Studio:

```powershell
New-Item -ItemType Directory -Force -Path "C:\Users\AlissonJr\MKList-Keys"

& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair `
  -v `
  -keystore "C:\Users\AlissonJr\MKList-Keys\mklist-release.jks" `
  -storetype PKCS12 `
  -keyalg RSA `
  -keysize 4096 `
  -validity 10000 `
  -alias mklist
```

O `keytool` vai pedir:
1. **Senha do keystore** (use uma senha forte e anote no seu gerenciador de senhas).
2. Seu nome, organização (pode colocar `MKlist`), cidade, estado e país (`BR`).
3. Confirmação (`yes`).

---

## 2. Backup obrigatório em pelo menos 2 locais seguros

Antes de compilar qualquer release pública, faça backup do arquivo `mklist-release.jks` **e** das senhas/alias em **pelo menos 2 lugares diferentes** (NUNCA dentro do Git):
1. Cofre criptografado de senhas (ex.: Bitwarden / KeePassXC / 1Password) com o arquivo `.jks` anexado.
2. Mídia física externa (pendrive guardado em local seguro) ou nuvem criptografada separada.

---

## 3. Configurar o build release local (Android Studio e Gradle)

1. Copie `keystore.properties.example` para `keystore.properties` na raiz de `e:\Android\MKList`.
2. Preencha `storeFile`, `storePassword`, `keyAlias` (`mklist`) e `keyPassword`.
3. O arquivo `keystore.properties` já está listado no `.gitignore` — confira sempre com `git status` que ele **não** aparece para commit.
4. Teste gerar o APK assinado com R8 ativado:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat :app:assembleGithubRelease
   ```
   O APK assinado será gerado em:
   `app/build/outputs/apk/github/release/app-github-release.apk`

---

## 4. Configurar os segredos no GitHub Actions (para releases automáticas)

Para o GitHub Actions assinar o APK automaticamente quando você criar uma tag (ex.: `v1.0.0`):

1. Converta seu `.jks` para texto Base64 no PowerShell (sem salvar no repositório):
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Users\AlissonJr\MKList-Keys\mklist-release.jks")) | Set-Clipboard
   ```
2. No GitHub, abra `AlissonJr98/MKList` → **Settings** → **Secrets and variables** → **Actions** → **New repository secret** e crie exatamente estes **4 segredos**:
   - `KEYSTORE_BASE64`: cole o texto Base64 da área de transferência
   - `KEYSTORE_PASSWORD`: a senha do keystore
   - `KEY_ALIAS`: `mklist`
   - `KEY_PASSWORD`: a senha da chave (no formato PKCS12 geralmente é igual à senha do keystore)

---

## 5. Preparação para a Google Play (Play App Signing sem desinstalar)

Quando você criar sua conta de desenvolvedor na Google Play no futuro:

1. Ao criar o app no **Google Play Console**, na etapa **Assinatura de apps do Google Play (Play App Signing)**, escolha **"Exportar e fazer upload de uma chave de um keystore Java"** (NÃO escolha "Deixar o Google gerar uma nova chave"!).
2. Baixe a ferramenta oficial **PEPK** (`pepk.jar`) fornecida pela própria tela da Play Console e siga o comando exibido lá usando o seu `mklist-release.jks` — isso envia sua chave original criptografada para o Google.
3. **Resultado:** o Google passará a assinar os downloads da Play Store com **a mesma assinatura** das suas releases do GitHub! Quem já tinha o MKlist instalado pelo GitHub poderá atualizar pela Play Store **sem perder dados e sem desinstalar**.
4. **Chave de upload (*Upload Key*):** depois de importar a chave de assinatura, você pode gerar uma segunda chave (chamada *Upload Key*) só para enviar os arquivos `.aab` para a Play Console. Se um dia a *Upload Key* vazar ou for perdida, o suporte da Play permite trocá-la sem afetar seus usuários, pois a chave final fica protegida no Google.
