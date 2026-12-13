# Changelog

Todas as mudanças relevantes do **MKlist** serão documentadas neste arquivo.

O formato segue o padrão [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/), e o versionamento segue [Semantic Versioning](https://semver.org/lang/pt-BR/).

## [1.2.1] - 2026-12-13
### Corrigido
- **Leitor de código de barras no build release (R8):** adicionadas regras ProGuard/R8 preservando os construtores de `ComponentRegistrar` (`BarcodeRegistrar`, `CommonComponentRegistrar`, `VisionCommonRegistrar`) e classes JNI do ML Kit / Barhopper que o R8 Full Mode removia no release.
- **Estabilidade da câmera no diálogo:** alterado `PreviewView` para modo `COMPATIBLE` (`TextureView`), liberação segura do `ProcessCameraProvider` sem travar a thread principal e fallback amigável caso a câmera não inicialize.

## [1.2.0] - 2026-12-13
### Adicionado
- **Nova Lista por Supermercado + Data automática + GPS:** ao criar uma lista, a data de hoje já vem preenchida automaticamente (com calendário opcional), o botão de GPS localiza supermercados próximos (via histórico offline por coordenada + OpenStreetMap gratuito), gera o nome automático (`Mercado • DD/MM/AAAA`), salva o mercado no histórico e oferece **Repetir última compra deste mercado** com 1 toque.
- **Leitor de Código de Barras (CameraX + ML Kit offline) + Modo Mercado:** identifica produtos na memória local instantânea ou via Open Food Facts / Open Products Facts (trazendo nome, categoria e foto real da embalagem), **decodifica etiquetas de balança brasileira** (EAN-13 iniciando com `2`), compara automaticamente com o preço da compra anterior e já pode marcar o item no carrinho.
- **100 fotos realistas de estúdio (WebP offline)** embutidas no catálogo de produtos (ex.: esponja de lavar louça, arroz, feijão, carnes, frutas, laticínios, higiene e limpeza — apenas ~309 KB no total) + botão **Tirar foto com a câmera** direto no editor de item.
- **Comparador de Preços por Supermercado:** o pop-up comparativo agora destaca o supermercado da última compra e onde foi encontrado o menor preço registrado.
- **Calculadora "Qual compensa mais? (kg / L / un)":** compare duas embalagens de tamanhos diferentes na prateleira e descubra instantaneamente qual economiza mais.
- **Migração segura Room `v2 → v3`:** novas tabelas `supermarkets` e `barcode_products`, preservando 100% das listas e históricos das versões anteriores.

## [1.1.0] - 2026-12-13
### Adicionado
- **Logo oficial MKList** aplicada como ícone adaptativo (`mdpi` a `xxxhdpi`), monocromático (Android 13+), legado (Android 7) e artes atualizadas da Play Store.
- **Nova identidade visual** em Material 3 (Azul-Marinho `#0D1323` + Ciano Elétrico + Índigo) alinhada à logo.
- **Modo Orçamento por lista:** defina um limite de gastos, acompanhe o saldo restante em tempo real com barra colorida (verde/âmbar/vermelho), alertas ao atingir 80% e ao ultrapassar 100%, e alternância entre *Lista total* e *No carrinho*.
- **Comparador de Preços entre compras:** tabela `price_history` (migração segura Room `v1 → v2`), card comparativo ao vivo no editor e pop-up ao escolher um item já comprado mostrando data, preço anterior, menor preço registrado e variação em reais e porcentagem.
- **Catálogo pronto de produtos (~96 itens de supermercado)** com avatares ilustrados, busca sem acento e adição em 1 toque, além de **fotos personalizadas por item** via Android Photo Picker (zero permissão de galeria).
- **Steppers rápidos `-` / `+`** direto nos cards dos itens para ajustar quantidades no corredor sem abrir o editor.
### Melhorado
- **Atualização automática mais limpa e fluida:** removidas referências técnicas ao Git/GitHub da interface, verificação imediata ao abrir o app (janela de 5 min), instalação disparada automaticamente ao fim do download e retomada automática após liberar permissão.

## [1.0.0] - 2026-12-12
### Adicionado
- Estrutura completa MVVM + Clean simplificada em Kotlin, Jetpack Compose e Material 3 (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 37`).
- Banco local Room com 5 tabelas, chaves estrangeiras, índices, schema exportado (`exportSchema = true`) e DataStore de preferências.
- Gestão completa de listas (criar, renomear, duplicar, arquivar, excluir) e itens (quantidade, 7 unidades, 11 categorias por corredor, preço unitário opcional, observação).
- Agrupamento por corredor, busca sem acento, *swipe* para marcar/excluir com Desfazer, reordenação por arrastar (*drag-and-drop*), totais em tempo real e compartilhamento em texto.
- Histórico de compras concluídas (com recriar lista), itens frequentes e autocompletar.
- Onboarding (3 telas), tema Claro/Escuro/Sistema + Material You, idiomas Português (padrão) e Inglês, e backup/restauração JSON via SAF.
- Lembretes por lista com WorkManager e permissão `POST_NOTIFICATIONS` sob demanda (Android 13+).
- Melhorias de acessibilidade (TalkBack headings, alvos >= 48dp, escalabilidade de fonte) e testes unitários + testes de UI Compose.
- Configuração de assinatura release (local + GitHub Secrets) e R8 (`minifyEnabled` + `shrinkResources`).
- Atualizador automático isolado no flavor `github` (GitHub Releases, throttle 12h, retomada HTTP Range, Wi-Fi-only, verificação SHA-256 obrigatória e instalador via FileProvider).
- Atualizador oficial Play In-App Updates (modo flexível) isolado no flavor `play`, Política de Privacidade PT/EN (GitHub Pages), Feature Graphic 1024×500 e guia completo da Play Store.
- Workflows do GitHub Actions: CI em PRs (`ci.yml`), release automática com APK + `.sha256` (`release-github.yml`) e template futuro para a trilha interna da Play (`release-play.yml.disabled`).
