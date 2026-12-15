# Registro de testes · MirandaTune Strings

## 15/12/2026 · Versão 1.1.0 em validação

[Código testado](https://github.com/Marcoferrera/MirandaTune-Strings/tree/76e8ff1) · [Compilação, testes e lint](https://github.com/Marcoferrera/MirandaTune-Strings/actions/runs/49536559154) · [Emulador](https://github.com/Marcoferrera/MirandaTune-Strings/actions/runs/49537045680) · [Reproduzir testes](DESENVOLVIMENTO.md)

O APK de distribuição local tem 758.779 bytes. Assinaturas v2 e v3, certificado compatível com a versão publicada, alinhamento de 16 KiB e permissão exclusiva de microfone foram verificados. A verificação da assinatura do AAB passou. O emulador utilizou a variante de debug.

A suíte anterior passou novamente. Os resultados numéricos adicionais abaixo foram obtidos com Clang em Windows x64. O GitHub Actions também executou os testes em Linux.

| Verificação | Método | Resultado |
|---|---|---|
| Detector YIN | 74 notas MIDI de 23 a 96 em A4 de 415, 440 e 466 Hz, com segundo harmônico | 222 aceitas. Maior erro de 1,29 cent |
| Comparação dos graves | Sinais de 30,87 e 41,2 Hz da suíte anterior | 30,849 e 41,2047 Hz, iguais à referência local na precisão exibida |
| Estabilidade | Sequência de mudanças isoladas e confirmadas, suavização e reinício | A primeira nota entrou imediatamente. Uma troca isolada foi rejeitada e duas leituras confirmaram a troca |
| Emulador | Android 15 x86_64, permissão pré-concedida | Abriu e exibiu a versão correta, o menu de afinação e Sobre |

A varredura cobre frequências e calibrações. O teste não percorre cada combinação de corda manual, capotraste e preset na interface. A repetição em instrumento físico continua necessária.

## 15/12/2026 · Antes da revisão 1.1

[APK 1.0.1](https://github.com/Marcoferrera/MirandaTune-Strings/releases/tag/v1.0.1) de 775219 bytes. Referência do código para a comparação local em [`3c8c447`](https://github.com/Marcoferrera/MirandaTune-Strings/tree/3c8c447). [Compilação e testes](https://github.com/Marcoferrera/MirandaTune-Strings/actions/runs/49382164520) · [Teste histórico de abertura em emulador](https://github.com/Marcoferrera/MirandaTune-Strings/actions/runs/49376937625).

O teste informal com outro afinador apresentou leituras coincidentes. O relato não informa modelo do aparelho, cordas, número de tentativas ou erro por nota. Não permite estimar uma taxa de acerto.

O YIN aceitou nove tons com decaimento e ruído leve e rejeitou silêncio e ruído gaussiano. O maior desvio observado foi de aproximadamente 1,18 cent em 30,87 Hz. A cobertura original não incluía troca rápida de corda nem o Si grave com A4 em 415 Hz.

Reexecução local em Windows x64 com Clang, C++17 e otimização O3. Cada par mostra entrada e saída em Hz.

30,87 → 30,849 · 41,2 → 41,2047 · 82,41 → 82,4068 · 110 → 109,996 · 146,83 → 146,835 · 196 → 196,004 · 246,94 → 246,951 · 329,63 → 329,665 · 440 → 440,078

O teste de sinal injeta amostras diretamente no detector. Ele não inclui o microfone, a interface ou a latência do aparelho.

## Validação física pendente

Em modo avião, conferir permissão negada, retomada após pausa e reprodução de referência sem leitura do próprio som. Usar outro afinador calibrado, manter distância e volume constantes e repetir dez vezes por corda, incluindo o Si grave, Drop D, Open G e capotraste. Repetir com ruído. Contabilizar ausências como falhas e medir o tempo até a primeira indicação estável por vídeo. Não anexar áudio ou dados pessoais.

| Data e versão | Aparelho e Android | Instrumento e condição | Referência e leitura | Tentativas e acertos | Falsos verdes | Latência mediana e p95 | Observações |
|---|---|---|---|---|---|---|---|
| Pendente | — | — | — | — | — | — | — |
