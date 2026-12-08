# WhatsTalk

App Android da Senembi T-Apps para praticar idiomas conversando por áudio, numa interface de
mensagens. **Sem IA generativa**: toda fala do contato está escrita em pacotes de lição; o app só
reconhece a fala do usuário e escolhe o próximo bloco da conversa.

> Estado: **1.0 para a Play** (dez/2026): 10 conversas de inglês básico, progresso local, anúncios AdMob.
> Decisões do projeto na nota "Projetos - WhatsTalk" do Second Brain (110204).

## Telas

- **Conversas**: lista estilo app de mensagens; cada lição é um contato. Progresso do curso,
  sequência de dias, aproveitamento por conversa (✓ %) e banner de anúncio embaixo.
- **Conversa**: chat por voz (ou digitando), tradução ao tocar no balão, "não sei dizer" em português,
  respostas possíveis (i), cartão de fim com aproveitamento, Repetir e Próxima.
- **Sobre**: como usar, microfone/privacidade, atalho para instalar o reconhecimento offline,
  política de privacidade, privacidade dos anúncios (UMP) e zerar progresso.

## Anúncios (AdMob)

- Banner adaptativo só na lista de conversas; intersticial ao **sair** de uma conversa concluída,
  no máximo 1 a cada 3 min. Nunca no meio da conversa.
- Consentimento pelo UMP (formulário só onde a lei exige; "Privacidade dos anúncios" no Sobre).
- IDs em `app/build.gradle.kts` (`cfg(...)`): padrão = IDs de **teste** do Google. Para produção,
  trocar os padrões ou criar as variáveis do repositório `ADMOB_APP_ID`, `ADMOB_BANNER`,
  `ADMOB_INTERSTITIAL` (Settings › Secrets and variables › Actions › Variables). Não são segredo.

## Release para a Play

1. Merge na `main` → CI gera `whatstalk-play-<versão>-unsigned.aab` + APK de teste numa
   pré-release deste repositório (`v1.0.N`; versionCode = número do run).
2. No **3Drawn-App**, Actions › "WhatsTalk - assinar .aab da Play" › Run workflow: assina com a
   chave de upload da Play (a mesma do 3Drawn e do Pizza 3D) e publica numa pré-release privada
   `whatstalk-play-v<versão>`. Esse é o arquivo para o Play Console.

Nenhuma chave, senha ou token fica neste repositório (ele é público).

## Como funciona

1. O contato fala uma frase em inglês (texto + voz).
2. O usuário responde pelo microfone (ou digita).
3. O motor normaliza o que foi reconhecido e procura a resposta no **bloco atual** do grafo:
   - acerto exato: **busca binária** num índice ordenado de frases normalizadas;
   - senão: comparação aproximada (distância de edição por palavras) só com as poucas respostas do bloco.
4. Resposta aceita → o contato responde com o bloco seguinte.
5. Não sabe dizer? Botão de tradução: o usuário fala **em português**, o app acha a resposta
   correspondente e mostra/fala a frase em inglês para ele repetir.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `engine/` | Motor em Kotlin puro (sem Android): modelo da lição, normalizador, índice com busca binária, similaridade, sessão de diálogo e validação do grafo. Testes na JVM. |
| `app/` | App Android (Kotlin + Jetpack Compose): tela de chat, reconhecimento de fala, voz. |
| `app/src/main/assets/packs/<idioma>/` | Pacote de idioma embutido: `pack.json` (manifesto) + lições JSON (+ áudios Opus no futuro). |

### Formato da lição

```json
{
  "id": "en-01-cafe", "language": "en-US", "base": "pt-BR", "title": "No café",
  "contact": { "name": "Emma", "avatar": "E" },
  "start": "greet",
  "blocks": [
    {
      "id": "greet",
      "say": { "text": "How are you today?", "pt": "Como você está hoje?", "audio": "audio/greet.opus" },
      "hint": "Diga que está bem.",
      "replies": [
        { "say": "I'm fine, thank you.", "pt": "Estou bem, obrigado.",
          "accept": ["fine thanks"], "acceptPt": ["tudo bem"], "next": "order" }
      ]
    },
    { "id": "order", "say": { "text": "Bye!" } }
  ]
}
```

Bloco sem `replies` encerra a lição. Os testes do motor validam todas as lições dos pacotes
(blocos inexistentes, inalcançáveis, falta de bloco final).

## Reconhecimento de fala

`SpeechRecognizer` do Android. No Android 12+ usa o reconhecedor **no aparelho** quando disponível;
se o pacote offline do idioma faltar, cai para o reconhecedor padrão com `EXTRA_PREFER_OFFLINE`.
O app não envia áudio a servidor nenhum.

## Build

```bash
./gradlew :engine:test        # testes do motor
./gradlew :app:assembleDebug  # APK de teste
```

O CI (`.github/workflows/android.yml`) roda os testes, o APK de teste e o `bundleRelease` a cada PR.

- applicationId: `com.senembi.whatstalk`
- minSdk 26, target/compileSdk 36
