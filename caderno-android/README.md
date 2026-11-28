# Caderno — editor de textos e anotações para Android

App no estilo **caderno** para escrever anotações, textos e lembretes. Funciona **100% offline** e tem **backup**.

📦 **APK pronto:** [`apk/Caderno-1.0.apk`](apk/Caderno-1.0.apk) (Android 8.0 ou superior)

## Funcionalidades

- **Folha pautada** com margem vermelha, como um caderno de verdade (tema claro e escuro automáticos).
- **Três tipos de página:** Anotação, Texto e Lembrete, com filtros na tela inicial.
- **Cadernos** para organizar: crie, renomeie, escolha a cor e exclua (as anotações não se perdem).
- **Lembretes** com data e hora: notificação no horário, mesmo com o app fechado; são reagendados depois que o celular reinicia.
- **Salvamento automático** enquanto você digita.
- **Busca** por título e conteúdo, **fixar** anotações no topo, **cores** por página, contagem de palavras e caracteres.
- **Compartilhar** o texto com outros apps (WhatsApp, e-mail...).
- **Desfazer** depois de excluir uma anotação.

### Offline
Tudo fica salvo no banco SQLite do próprio celular. O app não pede permissão de internet.

### Backup
1. **Exportar/Importar arquivo** `.json`: salve em Downloads, cartão SD, pendrive ou Google Drive e restaure neste ou em outro aparelho.
2. **Backup automático diário** no aparelho (guarda os 10 mais recentes), com botão "Fazer backup agora" e restauração com um toque.
3. **Backup de segurança** criado antes de qualquer restauração.
4. **Backup do Google/Android**: o app participa do backup do sistema quando ele está ativo.

## Instalação no celular
1. Copie `Caderno-1.0.apk` para o celular e toque nele.
2. Se pedido, permita "Instalar apps desconhecidos" para o app de arquivos/navegador.
3. Na primeira vez que criar um lembrete, permita as notificações. No Android 12 ou superior, se aparecer o aviso em **Lembretes**, ative "Alarmes e lembretes" para o horário ser exato.

> O APK é assinado com a chave de desenvolvimento (debug). Para publicar na Play Store, gere uma keystore própria e configure o `signingConfig` em `app/build.gradle.kts`.

## Compilar
Requisitos: JDK 17+ e Android SDK (platform 35). No Android Studio basta abrir a pasta `caderno-android`. Pelo terminal:

```bash
./gradlew assembleRelease   # gera app/build/outputs/apk/release/app-release.apk
```

## Estrutura
```
app/src/main/java/com/caderno/app/
├── data/        Modelos, banco SQLite, repositório e backup (JSON)
├── reminder/    Agendamento de alarmes, notificação e reagendamento ao reiniciar
└── ui/          Telas em Jetpack Compose (início, editor, lembretes, backup) e tema
```
Tecnologias: Kotlin, Jetpack Compose (Material 3), Navigation Compose, SQLite, AlarmManager.
