# MKlist

Aplicativo Android de listas de compras pensado para ser rápido, organizado por corredor de supermercado, 100% offline e respeitoso com a sua privacidade.

> **Status:** Em construção (Etapa 2 — Setup inicial concluído).

## Principais recursos (em desenvolvimento)
- Múltiplas listas de compras (criar, renomear, duplicar, arquivar, excluir)
- Categorias de supermercado com ícone, cor e agrupamento por corredor
- Cálculo automático de total estimado e total já marcado no carrinho
- Busca rápida, histórico de compras, itens frequentes e autocompletar
- Backup e restauração em JSON via seletor nativo do Android (SAF)
- Lembretes opcionais por lista
- Tema claro, escuro, sistema e cores dinâmicas (Material You)
- Idiomas: Português (padrão) e Inglês

## Variantes do app (*Product Flavors*)
- **`github`:** distribuição via GitHub Releases, com verificador de atualizações, conferência de integridade SHA-256 e instalação guiada.
- **`play`:** variante preparada para a Google Play Store, sem código nem permissões de download/instalação de APK, usando Play In-App Updates.

## Permissões declaradas
| Permissão | Variante | Motivo |
| :--- | :--- | :--- |
| `INTERNET` | Apenas `github` | Consultar a API pública do GitHub Releases e baixar o APK oficial. |
| `ACCESS_NETWORK_STATE` | Apenas `github` | Respeitar a preferência do usuário de baixar atualizações apenas no Wi-Fi. |
| `REQUEST_INSTALL_PACKAGES` | Apenas `github` | Solicitar ao Android a instalação do APK baixado após conferir o SHA-256. |

*(A permissão opcional `POST_NOTIFICATIONS` será adicionada na Etapa 8 exclusivamente para lembretes.)*

## Como compilar localmente
1. Abra a pasta do projeto no **Android Studio** (versão 2026.1.3+ ou compatível com AGP 9.3).
2. Aguarde a sincronização do Gradle.
3. No painel **Build Variants**, escolha `githubDebug` ou `playDebug`.
4. Clique em **Run** (ou rode no terminal):
   ```bash
   ./gradlew :app:assembleGithubDebug
   ./gradlew :app:assemblePlayDebug
   ./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
   ```

## Atualizações alternativas (Obtainium)
Quando publicarmos a primeira release no GitHub, também será possível acompanhar atualizações pelo aplicativo open-source [Obtainium](https://github.com/ImranR98/Obtainium) apontando para `https://github.com/AlissonJr98/MKList`.

## Licença
Distribuído sob a licença MIT. Veja [LICENSE](LICENSE) para mais detalhes.
