# TuningNow Android (APK) — `com.ibiapc.tuningnow`

Versão Android nativa do **TuningNow (v2.7)** usando **Capacitor + Kotlin**, com:

- **Fase 1:** Tela cheia imersiva, `FLAG_KEEP_SCREEN_ON`, trava de orientação paisagem (**Cockpit de Palco**), `VibrationEffect` nativo e **Widget 2×2** (`Ouvir Mic`, `Ruído 3s` e ícone de **Cockpit**).
- **Fase 2:** Captura nativa de áudio cru (`MediaRecorder.AudioSource.UNPROCESSED`, com fallback automático para `VOICE_RECOGNITION` e `MIC`), FFT Radix-2 de `16384` amostras em thread dedicada (`48 kHz`), interpolação parabólica e checagem de sub-harmônico.

## Como compilar o APK pelo GitHub Actions

1. Crie um repositório no GitHub (ex.: `tuningnow-android`) e envie **todos os arquivos e pastas deste zip** para a raiz (incluindo a pasta oculta `.github/workflows/build-android.yml`).
2. Abra a aba **Actions** no repositório.
3. O workflow **Build TuningNow Android APK** rodará automaticamente no push (ou clique em **Run workflow**).
4. Ao finalizar (~3–5 min), abra a execução e baixe o artifact **`TuningNow-debug-apk`**.
5. Extraia e instale `app-debug.apk` no seu Galaxy S25 Ultra.

## Como adicionar o Widget 2×2

1. Pressione e segure um espaço vazio na tela inicial do S25 Ultra.
2. Toque em **Widgets** → procure **TuningNow** → adicione o **TuningNow 2×2**.
3. Use os botões:
   - **`Ouvir Mic`** — abre já com o microfone ativo.
   - **`Ruído 3s`** — abre já aprendendo o ruído ambiente.
   - **Ícone de rotação (topo direito)** — abre travado em paisagem (**Cockpit de Palco**).

## Checklist de Testes (Galaxy S25 Ultra)

1. **Fonte de áudio nativa:** ao tocar em **`Ativar Mic`**, verifique o selo **`Fonte: UNPROCESSED`** (logo abaixo de `Ajuste Fino / Congelar Golpe`). Se aparecer `VOICE_RECOGNITION` ou `MIC`, o aparelho recusou `UNPROCESSED` e usou o fallback seguro.
2. **Permissão única:** feche o app completamente e reabra — não deve pedir permissão de microfone novamente.
3. **Widget 2×2 — sincronização:** mude o `Alvo Fixo` dentro do app, volte para a tela inicial e confirme se o Hz/nota atualizaram no widget.
4. **Widget 2×2 — ações diretas:** teste **`Ouvir Mic`**, **`Ruído 3s`** e o ícone de **Cockpit**.
5. **Trava de paisagem e tela cheia:** confirme se barra de status e navegação somem e se o botão **`Travar Paisagem`** alterna corretamente.
6. **Precisão em graves:** bata no surdo/bumbo e compare a repetibilidade em 3–5 golpes seguidos.
7. **Vibração:** com `Alvo Fixo` definido, acerte dentro da tolerância e confira o pulso curto no S25 Ultra.
