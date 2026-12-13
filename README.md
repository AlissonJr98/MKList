# MKlist

Aplicativo Android de listas de compras pensado para ser rápido, organizado por corredor de supermercado, 100% offline e respeitoso com a sua privacidade.

## Funcionalidades
- **Várias listas:** crie, renomeie, duplique, arquive e exclua listas ("Mercado do mês", "Churrasco", "Feira").
- **Organização por corredor:** 11 categorias de supermercado com ícone e cor próprios (Hortifruti, Padaria, Açougue, Laticínios, Bebidas, Mercearia, Congelados, Limpeza, Higiene, Pet e Outros).
- **Totais em tempo real:** preço unitário opcional por item, total estimado da lista e total já marcado no carrinho (moeda automática conforme o idioma do aparelho).
- **Gestos rápidos:** *swipe* para marcar/excluir com **Desfazer** no Snackbar, busca sem acento e modo de reordenação por arrastar (*drag-and-drop* + setas acessíveis para TalkBack).
- **Histórico e autocompletar:** sugestões baseadas nos itens usados, tela de compras anteriores (com recriar lista) e itens frequentes com adição em 1 toque.
- **Compartilhar lista:** exportação formatada como texto pronto para WhatsApp e outros apps.
- **Lembretes opcionais:** agendamento por lista com WorkManager e notificação (permissão pedida somente quando o usuário ativa).
- **Backup e restauração JSON:** via seletor nativo do Android (*Storage Access Framework*), sem permissão de armazenamento.
- **Aparência e Idiomas:** Material 3, tema Claro / Escuro / Sistema, Material You (Android 12+), Português (padrão) e Inglês.

## Instalação do APK (GitHub Releases)
1. Acesse a aba **Releases** em `https://github.com/AlissonJr98/MKList/releases`.
2. Baixe o arquivo `MKlist-vX.Y.Z-github.apk` da versão mais recente.
3. Abra o APK no seu Android e autorize a instalação de apps desconhecidos se solicitado.
4. **Aviso sobre o Play Protect:** em aplicativos instalados fora da Google Play Store, o Play Protect pode exibir um alerta padrão. O MKlist publica junto de cada release o arquivo `.sha256` para conferência de integridade (e o próprio atualizador interno verifica o hash antes de instalar).

## Como atualizar
- **Dentro do app (variante `github`):** o MKlist verifica novas releases automaticamente (no máximo 1× a cada 12h) ou manualmente em **Configurações → Verificar atualizações**, baixa o APK (com retomada e opção "Apenas Wi-Fi"), valida o hash **SHA-256** e guia a instalação.
- **Alternativa recomendada (Obtainium):** você também pode acompanhar as releases pelo aplicativo open-source [Obtainium](https://github.com/ImranR98/Obtainium) adicionando a URL `https://github.com/AlissonJr98/MKList`.

## Variantes do app (*Product Flavors*)
- **`github`:** distribuição via GitHub Releases, com atualizador próprio (OkHttp + SHA-256 + FileProvider).
- **`play`:** variante pronta para a Google Play Store, **sem** código de download de APK, **sem** OkHttp, **sem** `INTERNET` e **sem** `REQUEST_INSTALL_PACKAGES`. Usa **Play In-App Updates** em modo flexível.

## Permissões declaradas e justificativas
| Permissão | Variante | Motivo |
| :--- | :--- | :--- |
| `POST_NOTIFICATIONS` | `github` e `play` | Opcional (Android 13+): solicitada apenas quando você cria um lembrete para uma lista. |
| `INTERNET` | Apenas `github` | Consultar `api.github.com` (repositório público) e baixar o APK + `.sha256` oficial. |
| `ACCESS_NETWORK_STATE` | Apenas `github` | Verificar se o aparelho está no Wi-Fi quando "Baixar apenas no Wi-Fi" estiver ativo. |
| `REQUEST_INSTALL_PACKAGES` | Apenas `github` | Abrir o instalador do Android após validar a assinatura SHA-256 do APK baixado. |

## Como compilar localmente
1. Abra `e:\Android\MKList` no **Android Studio** (2026.1.3+ / AGP 9.3).
2. Escolha a variante `githubDebug` ou `playDebug` em **Build Variants** e clique em **Run**.
3. Via linha de comando:
   ```bash
   ./gradlew :app:assembleGithubDebug :app:assemblePlayDebug
   ./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
   ./gradlew :app:assembleGithubRelease :app:bundlePlayRelease
   ```

## Documentação adicional
- [Assinatura, Keystore, GitHub Secrets e Play App Signing](docs/ASSINATURA_E_KEYSTORE.md)
- [Preparação para a Google Play Store (textos, Data Safety, screenshots e checklist)](docs/PLAY_STORE_PREPARACAO.md)
- [Política de Privacidade (PT)](docs/privacy-policy-pt.md) | [Privacy Policy (EN)](docs/privacy-policy-en.md)

## Licença
Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).
