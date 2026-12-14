# MirandaTune Strings

**[⬇ Baixar APK para Android](https://github.com/Marcoferrera/MirandaTune-Strings/releases/latest/download/MirandaTune-Strings.apk)** · [Versões e hashes SHA-256](https://github.com/Marcoferrera/MirandaTune-Strings/releases)

Afine violão, guitarra e baixo de 4, 5 ou 6 cordas. Funciona offline no Android 8 ou superior e solicita apenas o microfone.

Abra o APK no celular para instalar. Se o Android pedir autorização, permita a instalação pelo navegador usado no download. Para atualizar, instale sobre a versão anterior.

![MirandaTune Strings](docs/banner.png)

## Como afinar

Escolha o instrumento e toque uma corda por vez. O seletor permite fixar uma corda ou usar a detecção automática. Toque na nota para ouvir a referência. A4 e capotraste ficam nas configurações. Verde indica até 5 cents de desvio.

O detector YIN usa janelas de 2.304 amostras, passos de 640 e confiança mínima de 0,75. Para conferir a precisão, compare dez toques por corda com uma referência externa. Inclua o Si grave do baixo e verifique erros de oitava.

## Desenvolvimento

A interface nativa usa AudioRecord em uma tarefa dedicada. O detector C++ recebe áudio mono a 22.050 Hz via JNI. A captura é suspensa durante a reprodução da referência.

Use JDK 17, Gradle 8.11.1, Android SDK 35, NDK 27.2.12479018 e CMake 3.22.1. Configure ANDROID_HOME. Execute na raiz do projeto.

    g++ -std=c++17 -O3 test.cpp -o test && ./test
    gradle assembleDebug assembleRelease bundleRelease lintDebug

O GitHub Actions também gera esses artefatos. O APK de debug é temporário. Os binários de release do CI precisam de assinatura própria. As chaves privadas ficam fora do projeto.

Os testes sintéticos cobrem silêncio, ruído e tons conhecidos. A validação física continua pendente. Confira a retomada do microfone após uma pausa e registre o erro e o tempo até a primeira leitura em cada aparelho.

Derivado de [Mirandatune](https://github.com/Marcoferrera/Mirandatune/tree/d89ed7c) · [Licença MIT](LICENSE) · [Privacidade](PRIVACIDADE.md) · [Divulgação](docs/LOJA.md)
