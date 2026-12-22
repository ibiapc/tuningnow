# TuningNow

**TuningNow** é um afinador acústico offline para bateria por frequência (**Hz**), desenvolvido como PWA 100% client-side (sem backend e sem dependências externas). Projetado com visual escuro minimalista (`#09090b`) para leitura rápida em ambientes com pouca luz — como palcos, estúdios e igrejas — especialmente no celular.

## Funcionalidades

* **Tela única focada na leitura:** exibe a frequência captada em destaque, a nota musical mais próxima, o desvio em Hz e cents, e a direção de ajuste (**`APERTE ↑`**, **`SOLTE ↓`** ou **`NO ALVO ✓`**).

* **Motor de precisão (v2.6):**

  * Atraso pós-ataque de **`50 ms`** para ignorar o clique inicial da baqueta.

  * **Janela de mediana** com filtro de estabilidade (**`±3.0 Hz`**) para descartar ruídos erráticos e leituras falsas.

  * `smoothingTimeConstant = 0.0` para leitura imediata sem arrasto.

  * **Foco automático** ao redor do **`Alvo Fixo`** (`0.72×` a `1.38×`) para evitar saltos para harmônicos ou outros tambores.

* **Perfil de ruído ambiente (`Aprender Ruído (3s)`):** analisa cada faixa de frequência por 3 segundos (percentil 75) e combina com **detecção de transiente** da baqueta para ignorar ruídos contínuos como ar-condicionado, ventilação e zumbidos da sala.

* **Modos de referência:**

  * **`Auto Nota`:** identifica automaticamente a nota cromática mais próxima do golpe.

  * **`Alvo Fixo`:** trava uma frequência exata para igualar todos os parafusos (*lugs*) da pele, com botões **`−` / `+`** e edição direta em Hz.

* **Botão `Usar como Alvo`:** transforma o último Hz captado em **`Alvo Fixo`** com um único toque.

* **Histórico dos últimos 4 golpes:** chips clicáveis em Hz para comparar parafusos lado a lado (tocar em qualquer chip define o valor como **`Alvo Fixo`**).

* **Feedback visual e tátil:**

  * Medidor horizontal com marcações de escala.

  * Cores semânticas discretas apenas nos estados (**verde** no alvo, **âmbar** fora do alvo).

  * Barra fina de contagem regressiva do **Congelar Golpe**.

  * Vibração curta no celular (`navigator.vibrate`) quando crava no alvo.

* **Filtros dinâmicos de frequência:**

  * **Graves:** `35–190 Hz` (bumbo e surdos)

  * **Padrão:** `55–440 Hz` (tons e uso geral)

  * **Agudos:** `140–850 Hz` (caixa e tons menores)

  * **Livre:** `30–1.1k Hz` (varredura completa)

* **Controles de áudio:** **Ajuste Fino (`±0.5 Hz`)**, **Congelar Golpe**, slider de **Sensibilidade (Gate)** com medidor **VU em dB** ao vivo, seletor de microfone e **`Reset Config`**.

* **Modo Paisagem (Cockpit de Palco):** ao deitar o celular, a interface se reorganiza automaticamente em tela cheia sem rolagem, com leitura gigante em Hz e controles compactos no rodapé.

* **PWA Offline:** mantém a tela ligada durante o uso (`Wake Lock`) e funciona sem internet graças ao Service Worker (`tuningnow-v2.6.0`).

## Como usar (Tutorial passo a passo)

### 1. Ative o microfone

Toque em **`Ativar Mic`** no topo da tela e permita o acesso ao microfone no navegador. Quando estiver ouvindo, o botão muda para um visual escuro discreto e a bolinha verde ao lado de **TuningNow** começa a pulsar.

### 2. (Opcional, recomendado em igrejas/salas ruidosas) Aprenda o ruído do ambiente

1. Com a bateria em silêncio, toque em **`Aprender Ruído (3s)`**.

2. Aguarde os 3 segundos enquanto o aplicativo mapeia o ar-condicionado ou o ruído de fundo da sala.

3. Quando aparecer **`Ruído Ativo ✓`**, o aplicativo passa a ignorar o som constante abaixo da margem aprendida e foca apenas no ataque da baqueta.

4. Se o ar-condicionado ligar/desligar ou o ambiente mudar, toque novamente para recalibrar ou use o botão **`×`** para limpar.

### 3. Escolha o filtro do tambor

Selecione a faixa compatível com o tambor que você vai afinar:

* **Graves (`35–190`)** para bumbo e surdos.

* **Padrão (`55–440`)** para tons médios.

* **Agudos (`140–850`)** para caixa.

* **Livre (`30–1.1k`)** se quiser medir qualquer peça sem restringir a faixa.

### 4. Ajuste a Sensibilidade (Gate), se necessário

Use a barra **VU em dB** abaixo do slider para ver o nível do som ambiente em tempo real. Mantenha o marcador do **Gate** ligeiramente acima do ruído da sala, mas abaixo do golpe da baqueta.

### 5. Meça e iguale os parafusos (*lugs*)

1. Posicione o celular próximo à pele (cerca de 2 a 5 cm do parafuso que vai medir) e dê um golpe firme perto do lug.

2. Observe o Hz captado. Se gostar da afinação desse primeiro lug, toque em **`Usar como Alvo`**.

3. O aplicativo entra em **`Alvo Fixo`** e passa a focar a busca ao redor dessa frequência.

4. Bata nos demais parafusos seguindo as indicações:

   * **`APERTE ↑`**: gire a chave de afinação para subir a frequência.

   * **`SOLTE ↓`**: afrouxe o parafuso para baixar a frequência.

   * **`NO ALVO ✓`**: o parafuso está dentro da tolerância (borda e indicador ficam verdes e o celular vibra rapidamente).

5. Use os **últimos 4 golpes** para comparar parafusos vizinhos sem precisar decorar valores.

### 6. Dicas para máxima precisão

* Abafe levemente a pele oposta com a mão ou um abafador para evitar ressonância cruzada.

* Use **`Ajuste Fino (±0.5 Hz)`** quando estiver nos últimos ajustes da caixa ou de um tom agudo.

* Deite o celular para ativar o **Modo Paisagem (Cockpit de Palco)** se quiser apoiar o aparelho mais longe dos olhos.

* Se precisar voltar ao padrão de fábrica dos controles, toque em **`Reset Config`** (reseta filtro, gate, perfil de ruído e alvo fixo).

## Como instalar no celular (PWA)

1. Abra o link do TuningNow no **Chrome** ou **Samsung Internet**.

2. Toque no menu do navegador e escolha **Instalar aplicativo** (ou **Adicionar à tela inicial**).

3. Após instalado, o app abre em tela cheia e funciona **100% offline**.

## Estrutura do projeto

```
.
├── .nojekyll
├── README.md           # Apresentação e tutorial de uso
├── index.html          # App completo (HTML, CSS e JS)
├── manifest.json       # Configuração PWA
├── sw.js               # Service Worker offline (tuningnow-v2.6.0)
├── netlify.toml        # Headers opcionais (para deploy no Netlify)
├── icon-192.png
└── icon-512.png

```
