# Política de Privacidade — MKlist

**Última atualização:** Dezembro de 2026  
**Desenvolvedor:** Alisson Junior (`AlissonJr98`)  
**Contato:** https://github.com/AlissonJr98/MKList/issues

## 1. Resumo
O **MKlist** foi desenvolvido para funcionar **100% localmente no seu dispositivo**. Nós **não coletamos, não armazenamos em servidores externos, não vendemos e não compartilhamos** nenhum dado pessoal ou conteúdo das suas listas de compras.

## 2. Dados armazenados no seu aparelho
Todas as suas listas de compras, itens, preços estimados, observações, histórico de compras, lembretes e preferências (tema e idioma) ficam salvos **exclusivamente no armazenamento interno do seu dispositivo Android** (Room e DataStore).

## 3. Backup e restauração
- **Backup manual (JSON):** realizado sob sua solicitação direta por meio do seletor nativo do Android (*Storage Access Framework*). O arquivo vai apenas para o local que você escolher.
- **Backup do sistema Android:** o aplicativo permite o backup padrão do Android exclusivamente para o banco de dados local e preferências, sob controle das configurações da sua conta Google no aparelho.

## 4. Conexão de rede e atualizações
- **Variante Google Play:** o aplicativo não possui permissão de acesso à internet (`INTERNET`) e não realiza nenhuma requisição de rede própria. Atualizações são gerenciadas pela Google Play Store.
- **Variante GitHub Releases:** utiliza acesso à internet exclusivamente para consultar o endpoint público `https://api.github.com/repos/AlissonJr98/MKList/releases/latest` e baixar o APK oficial e seu arquivo `.sha256` quando você autoriza a atualização. Nenhum dado pessoal ou identificador do usuário é enviado.

## 5. Permissões utilizadas
- **Notificações (`POST_NOTIFICATIONS` — opcional):** solicitada apenas quando você cria um lembrete para uma lista de compras.
- **Instalar pacotes (`REQUEST_INSTALL_PACKAGES` — apenas variante GitHub):** usada somente para iniciar a instalação do APK oficial após verificar o hash SHA-256. Não existe na variante Google Play.

## 6. Telemetria, anúncios e terceiros
O MKlist **não contém** SDKs de anúncios, rastreadores, analytics nem telemetria.

## 7. Crianças e adolescentes
Como o aplicativo não coleta nenhum dado pessoal, é seguro para públicos de todas as idades.

## 8. Alterações nesta política
Qualquer atualização desta política será publicada nesta página com a nova data de revisão.
