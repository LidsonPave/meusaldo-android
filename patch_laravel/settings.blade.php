@extends('layouts.app')
@section('title', 'Definições')
@section('content')
<div class="page-heading"><div><p class="eyebrow">PERSONALIZAÇÃO</p><h1>Definições</h1><p class="muted">O MeuSaldo ao teu gosto, sem complicações.</p></div></div>
<div class="notice" role="status" style="margin-bottom:1rem;">
  <x-icon name="shield-check"/>
  <div><strong>Bloqueio no navegador desactivado por segurança.</strong>
  <p class="muted small">O bloqueio antigo da versão web continua desligado para evitar ciclos de bloqueio. O desbloqueio por impressão digital é configurado apenas na aplicação Android de teste. O login normal continua activo.</p></div>
</div>
<div class="account-layout settings-layout">
  <div class="account-settings-column">
    <section class="panel account-panel">
      <div class="settings-heading"><span class="symbol mint"><x-icon name="sun"/></span><div><h2>Aparência</h2><p class="muted small">Escolhe como preferes ver a aplicação.</p></div></div>
      <div class="theme-choice-grid" role="group" aria-label="Tema da aplicação">
        <button class="theme-choice" type="button" data-set-theme="light" aria-pressed="false"><x-icon name="sun" :size="22"/> Claro</button>
        <button class="theme-choice" type="button" data-set-theme="dark" aria-pressed="false"><x-icon name="moon" :size="22"/> Escuro</button>
        <button class="theme-choice" type="button" data-set-theme="auto" aria-pressed="false"><x-icon name="monitor" :size="22"/> Automático</button>
      </div>
      <p class="muted small settings-helper">O tema fica guardado neste dispositivo.</p>
    </section>

    <section class="panel account-panel" id="meusaldo-native-security" style="display:none" aria-labelledby="android-biometria-titulo">
      <div class="settings-heading"><span class="symbol mint"><x-icon name="shield-check"/></span><div><h2 id="android-biometria-titulo">Impressão digital (Android)</h2><p class="muted small">Bloqueio nativo ao sair e voltar à aplicação.</p></div></div>
      <p class="muted small">Ao tocar em <strong>Configurar bloqueio</strong>, podes activar o sensor e escolher: imediatamente, após 1 minuto ou após 30 minutos. O leitor aparece ao tocar em Desbloquear no ecrã bloqueado.</p>
      <a class="btn primary" href="meusaldo://seguranca"><x-icon name="shield-check"/> Configurar bloqueio</a>
      <p class="muted small settings-helper">Funciona apenas dentro da aplicação Android; não bloqueia o Chrome nem protege a base de dados sem autenticação Laravel.</p>
    </section>
    <section class="panel account-panel">
      <div class="settings-heading"><span class="symbol blue"><x-icon name="eye-off"/></span><div><h2>Privacidade no ecrã</h2><p class="muted small">Oculta ou mostra os valores financeiros apresentados.</p></div></div>
      <button class="setting-action-row" type="button" data-privacy-switch aria-pressed="false">
        <span>Ocultar os valores</span><span class="setting-switch" aria-hidden="true"></span>
      </button>
      <p class="muted small settings-helper">Esta opção só desfoca os números. Não substitui a palavra-passe nem protege contra o acesso à conta.</p>
    </section>
  </div>
  <div class="account-settings-column">
    <section class="panel account-panel">
      <div class="settings-heading"><span class="symbol violet"><x-icon name="lock-keyhole"/></span><div><h2>Alterar palavra-passe</h2><p class="muted small">Protege o acesso à tua conta.</p></div></div>
      <form method="POST" action="{{ route('settings.password') }}" class="account-form">
        @csrf @method('PUT')
        <label>Palavra-passe actual<input type="password" name="current_password" autocomplete="current-password" required></label>
        <label>Nova palavra-passe<input type="password" name="password" autocomplete="new-password" minlength="8" required></label>
        <label>Confirmar nova palavra-passe<input type="password" name="password_confirmation" autocomplete="new-password" minlength="8" required></label>
        <button class="btn primary" type="submit"><x-icon name="shield-check"/> Actualizar palavra-passe</button>
      </form>
    </section>
    <section class="panel account-panel settings-account-card">
      <div class="settings-heading"><span class="symbol mint"><x-icon name="user-round"/></span><div><h2>A minha conta</h2><p class="muted small">Fotografia, nome e email.</p></div></div>
      <a class="setting-nav-link" href="{{ route('profile.index') }}">Abrir perfil <x-icon name="chevron-right"/></a>
      <form method="POST" action="{{ route('logout') }}">@csrf<button class="btn subtle account-logout" type="submit"><x-icon name="log-out"/> Terminar sessão</button></form>
    </section>
  </div>
</div>
<script>
  // Esta secção só é mostrada no invólucro nativo MeuSaldo Android.
  if (navigator.userAgent.includes('MeuSaldoAndroid/0.8')) {
    const nativeCard = document.getElementById('meusaldo-native-security');
    if (nativeCard) nativeCard.style.display = '';
  }
</script>
@endsection
