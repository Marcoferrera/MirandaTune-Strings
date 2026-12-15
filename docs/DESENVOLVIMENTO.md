# Desenvolvimento · MirandaTune Strings

## Ambiente

Use JDK 17, Gradle 8.11.1 instalado no PATH, SDK Android 35, NDK 27.2.12479018 e CMake 3.22.1. Defina `ANDROID_HOME` ou indique o SDK em `local.properties`. O teste nativo de mesa precisa de um compilador C++17.

Execute na raiz do repositório, em Bash.

```bash
mkdir -p build/tests
g++ -O3 -std=c++17 tests/detector.cpp -o build/tests/detector
./build/tests/detector
javac -encoding UTF-8 -d build/tests src/main/java/io/github/marcoferrera/strings/PitchDisplay.java tests/*.java
java -cp build/tests io.github.marcoferrera.strings.PitchDisplayTest
gradle assembleDebug assembleRelease bundleRelease lintDebug
```

O [fluxo Android](../.github/workflows/android.yml) compila as arquiteturas arm64-v8a, armeabi-v7a e x86_64. Os arquivos ficam em `build/outputs/apk` e `build/outputs/bundle`. O APK de debug serve para desenvolvimento. O APK e o AAB de distribuição saem sem assinatura da integração contínua. Mantenha chaves e senhas fora do Git.

Para testar a abertura no emulador, execute [Teste de abertura](../.github/workflows/device.yml) em Actions, informando o identificador numérico de uma execução Android bem-sucedida deste repositório com artefatos ainda disponíveis. Confira as capturas anexadas à execução.

## Caminho do áudio

A atividade em `src/main/java/io/github/marcoferrera/strings` coordena a tela, preferências e captura mono PCM de 16 bits a 22.050 Hz. O trabalho de áudio ocorre fora da interface. A ponte JNI chama [engine.cpp](../src/main/cpp/engine.cpp). A pausa da atividade invalida resultados anteriores.

O YIN usa janelas de 2.304 amostras (104,5 ms) com avanço de 640 amostras após detecção e 1.152 quando não há leitura. A busca termina no primeiro mínimo normalizado válido. A interpolação preserva o cálculo normalizado nos graves e usa diferenças originais nos períodos curtos. Há verificação da energia da fundamental e um limiar de confiança de 0,75.

`PitchDisplay.java` confirma uma mudança de nota em duas leituras e suaviza apenas a posição do ponteiro. O estado verde usa o desvio atual sem filtragem. A janela de captura não equivale ao tempo de resposta total do aparelho.

## Revisão antes de publicar

- Execute os testes em [tests](../tests) e registre limitações e resultados em [TESTES.md](TESTES.md).
- Confira número de versão, assinatura compatível, permissão exclusiva de microfone e instalação sobre a versão anterior.
- Use o nome `MirandaTune-Strings.apk` na publicação para preservar o download direto. Inclua o SHA-256 e mantenha o histórico atualizado.
- Ao abrir uma issue, informe versão, modelo, Android, condição de teste e resultado esperado e observado. Evite dados pessoais.
