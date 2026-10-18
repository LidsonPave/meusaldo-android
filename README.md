# MeuSaldo Android v0.8 — protótipo com impressão digital

**Estado: protótipo de testes (código-fonte, NÃO é um APK pré-compilado).**

Esta versão preserva o MeuSaldo Laravel v0.7.1 estável. A segurança biométrica ocorre **num invólucro Android nativo** usando `android.hardware.biometrics.BiometricPrompt`, que apresenta o pedido de autenticação do Android, em vez de pedir uma passkey do navegador. Só poderá ser testada num aparelho Android 10+ com impressão digital (biometria compatível) previamente registada.

## O que faz

- Ecrã de bloqueio de fundo escuro, ícone verde, título «MeuSaldo bloqueado» e botão «Desbloquear».
- Ao tocar em Desbloquear, chama `BiometricPrompt` com **apenas biometria**; não acrescenta PIN ao pedido biométrico.
- O PIN do Android só está disponível no botão secundário de **recuperação** (escolha explícita, não automática).
- Activa o bloqueio apenas depois de um teste biométrico bem-sucedido.
- Bloqueia quando o app sai de primeiro plano: **imediatamente**, **após 1 minuto**, **após 30 minutos**.
- Mantém o Laravel a gerir o login, as carteiras, os movimentos e todos os dados.
- Não cria nem altera tabelas, não instala WebAuthn e não volta a activar o bloqueio defeituoso da v0.7.

### Limites importantes

1. **Só funciona ao abrir o MeuSaldo pela aplicação Android compilada.** Não pode bloquear o Chrome nem o acesso a `http://localhost:8000` fora da aplicação. A autenticação Laravel continua indispensável.
2. Não garante uma modalidade biométrica específica em todos os aparelhos; o Android controla o prompt, e a versão de teste aceita autenticação biométrica de classe forte quando disponível.
3. Continua a ser necessário **iniciar o Laravel no Termux**; esta app limita-se a abri-lo. Não funciona se o Termux parar o servidor.
4. Cookies do WebView são diferentes dos do Chrome: na primeira abertura poderás ter de iniciar sessão novamente.
5. É apenas um **bloqueio local de privacidade**; uma versão pública necessita de revisão de segurança, API HTTPS, gestão de sessões e testes nativos adicionais.
6. Activa `FLAG_SECURE` quando o bloqueio está ligado; por isso, capturas de ecrã da aplicação podem ficar impedidas até desactivares o bloqueio.

## A. Preparar o Laravel (Termux)

Confirma que tens instalada a correcção v0.7.1 (sem ciclos de bloqueio). Copia esta pasta para `~/storage/downloads` e executa o instalador da integração:

```bash
cd ~
unzip ~/storage/downloads/MeuSaldo_Android_v0.8_teste.zip -d ~/meusaldo-android-v08
bash ~/meusaldo-android-v08/MeuSaldo_Android_v0.8_teste/patch_laravel/aplicar_no_termux.sh
cd ~/meusaldo-v0.1
bash scripts/preparar_e_iniciar.sh
```

## B. Compilar o APK (GitHub Actions; pode ser feito pelo telemóvel)

Ainda não existe APK compilado neste pacote. Uma forma de o construir sem Android Studio instalado no telemóvel:

1. Cria um **repositório privado** no GitHub para esta pasta. Não incluas o `.env`, a base de dados ou ficheiros com dados pessoais.
2. Coloca o **conteúdo desta pasta** na raiz do repositório (incluindo a pasta `.github/workflows`). Para ficheiros e pastas, é mais simples usar Git no Termux:

```bash
cd ~/meusaldo-android-v08/MeuSaldo_Android_v0.8_teste
git init
git add .
git commit -m 'Protótipo MeuSaldo Android v0.8'
git branch -M main
git remote add origin https://github.com/SEU_UTILIZADOR/SEU_REPOSITORIO.git
git push -u origin main
```

3. No GitHub, abre **Actions → Compilar MeuSaldo Android (teste) → Run workflow** (ou aguarda o workflow do primeiro push).
4. No resultado da execução, descarrega o artefacto **MeuSaldo-Android-v0.8-teste**, extrai o ZIP e instala `app-debug.apk` no Android. O APK de debug é para testes e não está preparado para Play Store.
5. Inicia o servidor Laravel no Termux antes de abrir a app. Ela utiliza `http://127.0.0.1:8000`.

**Alternativa:** abrir esta pasta no Android Studio e executar `assembleDebug` com JDK 17, Android SDK 35 e Gradle 8.7.

## C. Activar o sensor

1. Abre a aplicação Android MeuSaldo compilada, inicia sessão no Laravel e entra em **Mais → Definições → Impressão digital (Android) → Configurar bloqueio**.
2. Escolhe **Activar bloqueio biométrico** e confirma a tua impressão digital no pedido do Android.
3. Selecciona **Bloquear após… → Após 1 minuto** (ou outro tempo).
4. Sai da aplicação, espera o tempo escolhido e regressa.
5. No ecrã «MeuSaldo bloqueado», toca em «Desbloquear» e usa o sensor.
6. Se a impressão digital não estiver disponível, existe **Utilizar PIN do dispositivo (recuperação)** como alternativa explícita.

A biometria não é activada automaticamente e não altera a palavra-passe da tua conta Laravel.

## Ficheiros importantes

- `app/src/main/java/mz/meusaldo/app/MainActivity.java` — WebView, segurança nativa e bloqueio.
- `app/src/main/AndroidManifest.xml` — permissões e Activity.
- `.github/workflows/compilar-apk.yml` — compilação de APK via GitHub.
- `patch_laravel/aplicar_no_termux.sh` — acrescenta ligação à segurança nativa nas Definições, com backup.

## Validação nesta entrega

Foram realizadas verificações estáticas de estrutura, XML, referências e integridade do ZIP. **Não foi compilado um APK nem testado o leitor no teu dispositivo**: não há Android SDK neste ambiente. Trata a primeira utilização como um teste e comunica qualquer erro antes de adoptar o bloqueio no dia-a-dia.
