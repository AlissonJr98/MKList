# Preparação Completa para a Google Play Store — MKlist

Este documento deixa tudo pronto para o dia em que você criar sua conta de desenvolvedor na Google Play Console, sem precisar refazer código ou textos.

---

## 1. Textos da Loja (PT-BR e EN)

### Português (Brasil)
- **Título do app (6/30 caracteres):**  
  `MKlist` *(ou `MKlist: Lista de Compras` — 24/30 caracteres)*
- **Descrição curta (76/80 caracteres):**  
  `Organize listas de compras por corredor, controle gastos e use 100% offline.`
- **Descrição completa:**
  > Faça compras mais rápido e sem esquecer nada com o **MKlist** — um aplicativo de listas de compras simples, moderno, privado e 100% offline.
  >
  > **O que você pode fazer no MKlist:**
  > • **Várias listas:** separe "Mercado do mês", "Feira", "Churrasco" ou "Farmácia". Crie, renomeie, duplique e arquive facilmente.
  > • **Agrupamento por corredor:** 11 categorias de supermercado (Hortifruti, Padaria, Açougue, Laticínios, Bebidas, Mercearia, Congelados, Limpeza, Higiene, Pet e Outros) com ícone e cor próprios.
  > • **Controle de orçamento:** adicione preços unitários opcionais e acompanhe em tempo real o total estimado e o valor que já está no carrinho.
  > • **Rápido de usar:** arraste para marcar como comprado ou excluir (com opção de Desfazer), reorganize a ordem dos itens e encontre qualquer produto com busca inteligente sem precisar digitar acentos.
  > • **Histórico e autocompletar:** aproveite sugestões dos itens que você mais compra e recrie listas anteriores com um toque.
  > • **Lembretes opcionais:** agende notificações para não esquecer suas compras.
  > • **Compartilhamento fácil:** envie sua lista formatada para WhatsApp ou qualquer app de mensagens.
  > • **Backup em JSON:** exporte e restaure suas listas quando quiser, sem pedir permissão de armazenamento.
  > • **Visual moderno:** Material 3, tema claro, escuro, automático e cores dinâmicas (Material You).
  >
  > **Privacidade em primeiro lugar:** sem login obrigatório, sem anúncios, sem rastreadores e sem enviar seus dados para servidores externos.

### English (US)
- **App Title (21/30 chars):**  
  `MKlist: Shopping List`
- **Short Description (74/80 chars):**  
  `Organize grocery lists by aisle, track spending, and shop 100% offline.`
- **Full Description:**
  > Shop faster and never forget an item with **MKlist** — a clean, private, 100% offline grocery and shopping list app.
  >
  > **Key Features:**
  > • **Multiple lists:** keep separate lists for weekly groceries, BBQ, or pharmacy. Create, rename, duplicate, and archive with ease.
  > • **Aisle grouping:** 11 supermarket categories (Produce, Bakery, Butcher, Dairy, Beverages, Pantry, Frozen, Cleaning, Personal Care, Pet, Other) with distinct icons and colors.
  > • **Budget tracking:** add optional unit prices and see your estimated total and in-cart spending update live.
  > • **Fast gestures:** swipe to check off or delete (with Undo), drag to reorder items, and filter instantly with accent-insensitive search.
  > • **History & autocomplete:** reuse frequent items in one tap and recreate past shopping trips.
  > • **Optional reminders:** schedule notifications so you never miss a trip.
  > • **Easy sharing:** share formatted plain-text lists via WhatsApp or any messaging app.
  > • **JSON backup & restore:** export and restore your lists with Android's native file picker (no storage permission required).
  > • **Modern Material 3 UI:** Light, Dark, System theme, and Material You dynamic colors.
  >
  > **Privacy first:** no accounts, no ads, no tracking, and zero external data collection.

---

## 2. Rascunho das Respostas da Play Console

### Segurança dos Dados (*Data Safety*)
- **O app coleta ou compartilha algum tipo de dado obrigatório do usuário?** → **Não**
- **Os dados são criptografados em trânsito?** → Não aplicável (o flavor `play` não coleta nem transmite dados do usuário).
- **URL da Política de Privacidade:** `https://alissonjr98.github.io/MKList/privacy-policy.html` *(ative GitHub Pages em Settings → Pages → Branch `main` → pasta `/docs`)*.

### Classificação de Conteúdo (*Content Rating — IARC*)
- Categoria: **Utilitários / Produtividade** (sem violência, sem interação entre usuários, sem compras, sem localização).
- Resultado esperado: **Livre (L)** no Brasil / **Everyone (E)** no ESRB / **PEGI 3**.

### Público-Alvo (*Target Audience*)
- Selecione **13 anos ou mais** (ex.: 13–15, 16–17, 18+) — ou todas as idades, evitando declarar apelo infantil específico se não desejar as regras extras do programa *Families*.

### Anúncios (*Ads*)
- **Seu app contém anúncios?** → **Não**.

---

## 3. Recursos Gráficos e Guia de Screenshots

- **Ícone de alta resolução (512×512 PNG):** exporte `ic_launcher_foreground.xml` + fundo `#1B6B4A` no Android Studio (**File → New → Image Asset → Launcher Icons** gera o `ic_launcher-playstore.png` em 512×512 automaticamente!).
- **Feature Graphic (1024×500 PNG):** já gerado em [docs/assets/feature-graphic-1024x500.png](assets/feature-graphic-1024x500.png).
- **Screenshots recomendados (mínimo 2, ideal 5–6 em 1080×1920 ou 1080×2400):**
  1. Tela inicial com 2–3 listas ("Mercado do mês", "Churrasco") mostrando barra de progresso e totais.
  2. Detalhes da lista agrupada por corredor (Hortifruti, Padaria, Açougue) com barra de totais visível.
  3. BottomSheet de Adicionar Item mostrando chips de autocompletar e categorias.
  4. Tela de Histórico / Itens Frequentes.
  5. Tela de Configurações em **Modo Escuro** mostrando Tema, Idioma e Backup JSON.

---

## 4. Checklist de Requisitos Vigentes da Google Play (Verificados em 2026)

- [x] **`targetSdk = 36` (Android 16):** obrigatório desde **31 de agosto de 2026** para novos apps e atualizações. Já configurado!
- [x] **Formato Android App Bundle (`.aab`):** gerado por `./gradlew :app:bundlePlayRelease`.
- [x] **Flavor `play` 100% isolado:** ZERO `REQUEST_INSTALL_PACKAGES`, ZERO `INTERNET`, ZERO OkHttp; usa **Play In-App Updates** em modo flexível (`PlayAppUpdater`).
- [x] **Política de Privacidade hospedável:** pronta em `docs/privacy-policy.html` (PT e EN).
- [ ] **Taxa única de registro de desenvolvedor Google Play** (US\$ 25) + verificação de identidade da conta pessoal.
- [ ] **Play App Signing com importação da SUA chave original** (`mklist-release.jks` via PEPK — veja `docs/ASSINATURA_E_KEYSTORE.md`).
- [ ] **Teste Fechado obrigatório para contas pessoais novas (regra vigente):**
  - Mínimo de **12 testadores** inscritos continuamente (anteriormente eram 20; Google reduziu para 12).
  - Durante **14 dias consecutivos** na trilha de **Teste Fechado** (*Closed Testing*) — o Teste Interno *não* conta para os 14 dias.
  - **Dica prática:** convide **15 a 20 amigos/familiares** para garantir folga caso alguém desinstale ou saia do teste no meio do prazo!

---

## 5. Roteiro de Publicação: Interno → Fechado → Produção

1. **Teste Interno (*Internal Testing*):**
   - Ative o workflow `.github/workflows/release-play.yml` (ou envie `app-play-release.aab` manualmente).
   - Teste em 1–3 aparelhos seus (instalação limpa e atualização sobre uma versão vinda do GitHub para confirmar a mesma assinatura!).
2. **Teste Fechado (*Closed Testing* — 14 dias):**
   - Promova o mesmo `.aab` do Teste Interno para uma trilha de Teste Fechado.
   - Adicione a lista de e-mails de 15–20 testadores, compartilhe o link de inscrição e peça que instalem e abram o app periodicamente durante 14 dias.
   - Colete feedback real e publique correções se necessário.
3. **Produção (*Production*):**
   - Após completar os 14 dias contínuos com ≥ 12 testadores, clique em **Solicitar acesso à produção** no painel da Play Console.
   - Responda o questionário curto sobre como testou o app e o feedback recebido (revisão leva até ~7 dias).
   - Com a aprovação, clique em **Promover para Produção**!
