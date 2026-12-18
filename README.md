# TuningNow

Afinador acústico RTA offline para bateria por frequência (Hz), com modos **Livre** e **Preset**, gerenciamento de kits em `localStorage` e filtros dinâmicos por tambor.

## Estrutura

```text
.
├── .nojekyll
├── README.md
├── index.html          # App completo (HTML, CSS e JS)
├── manifest.json       # Configuração PWA
├── sw.js               # Service Worker offline (tuningnow-v2.0.0)
├── netlify.toml        # Headers opcionais (se publicar no Netlify)
├── icon-192.png
└── icon-512.png
```

## Como publicar no GitHub Pages

1. Crie um repositório público no GitHub (ex.: `tuningnow`) e envie os arquivos desta pasta para a raiz.
2. Vá em **Settings → Pages**.
3. Em **Build and deployment**, selecione **Deploy from a branch**, branch `main`, pasta `/ (root)` e clique em **Save**.
4. Abra o endereço publicado no celular e use **Instalar aplicativo**.
