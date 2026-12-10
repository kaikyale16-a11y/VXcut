# VXcut — Editor de vídeo para Android

Editor de vídeo completo em um único arquivo web (`www/index.html`), empacotado
para Android com [Capacitor](https://capacitorjs.com/). Timeline com cortes
magnéticos, texto, transições, áudio, correção de cor, LUTs, legendas,
keyframes, efeitos, chroma key, PiP, Beat Sync e exportação MP4/WebM.

Versão web (sem instalar nada): https://muse.ai/s/editor-de-video-pxq6txysixdqs3/Hhn6nQp0UCh9lHi2_--SeaMQnjBlV5f8b3FtAinBNmk

## Baixar o APK

A cada push na branch `main`, o GitHub Actions compila o APK debug e publica
na release **v0.1.0-debug** (aba Releases, arquivo `app-debug.apk`).

Para instalar no celular: baixe o APK, permita "instalar de fontes
desconhecidas" e instale. É uma versão de teste (debug), sem assinatura de
loja — não serve para publicar na Play Store.

## Como compilar localmente

Pré-requisitos: Node.js 20+, Java 17+, Android SDK com `ANDROID_HOME`
configurado.

```bash
npm install
npx cap sync android
cd android && ./gradlew assembleDebug
# APK em android/app/build/outputs/apk/debug/app-debug.apk
```

> O `gradlew` precisa do `gradle/wrapper/gradle-wrapper.jar`, que não vai
> para o repositório. Sem ele, gere o wrapper com `gradle wrapper` ou
> compile direto com `gradle assembleDebug` dentro de `android/`.

## Estrutura

- `www/index.html` — o editor inteiro (HTML/CSS/JS em um arquivo só)
- `www/assets/music/` — trilhas de música `.mp3` (ver "Músicas" abaixo)
- `android/` — projeto Android gerado pelo Capacitor
- `android/app/src/main/java/com/vexa/vxcut/MainActivity.java` — activity
  principal, com suporte a download de arquivos (o editor exporta vídeo,
  projeto `.vxcut.json` e LUT `.cube` por links `blob:`, que o WebView
  comum não salva sozinho)
- `.github/workflows/build-apk.yml` — build automático do APK

## Músicas

A biblioteca tem 32 trilhas (`www/assets/music/*.mp3`), mas os arquivos de
áudio **não estão neste repositório**: eles ficavam no servidor onde o app
web estava hospedado e não puderam ser baixados na hora da migração. Sem
eles, a lista de músicas aparece no editor, mas as trilhas não tocam.

Para restaurar: coloque os arquivos `<id>.mp3` em `www/assets/music/`
(ids em `www/index.html`, variável `MUSIC_TRACKS`) e rode
`npx cap sync android` antes de compilar.

## Limitações conhecidas (versão debug)

- Biblioteca de músicas vazia sem os MP3s (ver acima).
- Remoção de fundo com IA, transcrição de legendas e rastreamento automático
  dependem de internet e do Chrome na primeira vez (download de modelos);
  não foram testados em aparelho real.
- Exportação MP4 só quando o aparelho/navegador suporta; senão sai WebM.
- Projetos são salvos no aparelho (localStorage / arquivo `.vxcut.json`).
  Não há sincronização em nuvem.
- Vídeos exportados muito longos podem demorar para salvar, pois o download
  passa por base64 dentro do WebView.

## Licença

Uso pessoal do projeto VXcut / VEXA PRODUCTIONS.
