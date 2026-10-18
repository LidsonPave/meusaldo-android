# Validação — MeuSaldo Android v0.8 (protótipo)

- XML AndroidManifest, theme e ícone: análise XML sem erros.
- Java MainActivity: análise sintáctica usando JavaCompiler/JavacTask.parse sem erros.
- Script Termux: simulação sobre projecto isolado com .env preservado, cópia de segurança e segunda execução idempotente.
- APK Android: NÃO compilado (Android SDK não disponível no ambiente).
- Teste do leitor biométrico e de eventos background/foreground: NÃO realizado; requer instalação num Android real.
- Chrome: o bloqueio web defeituoso permanece desactivado; o wrapper nativo apenas protege a interface da sua própria aplicação.
- Dados pessoais: nenhuma migração ou escrita no banco de dados introduzida.
