# Changelog

Todas as mudanças relevantes do **MKlist** serão documentadas neste arquivo.

O formato segue o padrão [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/), e o versionamento segue [Semantic Versioning](https://semver.org/lang/pt-BR/).

## [0.1.0] - 2026-12-12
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
