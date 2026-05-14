# 🤖 Robot Builder - Coroutines Lab

Este projeto é um laboratório prático desenvolvido para ensinar os fundamentos das **Kotlin Coroutines** e da **Concorrência Estruturada** no Android, utilizando **Jetpack Compose** para tornar visível o comportamento assíncrono.

## 🎯 Objetivos Didáticos

O foco principal é permitir que o aluno visualize:
1. Como coordenar tarefas paralelas e sequenciais.
2. Como funciona a hierarquia de escopos e a propagação de erros.
3. Como o cancelamento e as falhas se comportam na **Concorrência Estruturada**.

---

## 🛠️ Conceitos de Coroutines Explorados

### 1. Hierarquia de Escopos (Scopes)
O projeto utiliza três níveis de escopo para demonstrar controle e isolamento:
- **`rememberCoroutineScope()`**: Escopo vinculado ao ciclo de vida da UI. Garante que as coroutines parem se o usuário sair desta tela.
- **`supervisorScope`**: Atua como um "isolador de falhas". Ele permite que uma falha em uma das tarefas de construção não cancele o escopo principal, possibilitando que o usuário tente novamente (Restart) sem fechar o app.
- **`coroutineScope`**: Cria um grupo de tarefas "irmãs". Se uma tarefa dentro deste bloco falhar, este escopo cancela automaticamente todas as outras tarefas do grupo antes de relançar o erro.

### 2. Dispatchers (Contextos de Execução)
- **`Dispatchers.Default`**: Utilizado para a fundação (Laying Bricks), simulando tarefas que exigem esforço da CPU.
- **`Dispatchers.IO`**: Utilizado para os pedidos (Ordering Windows/Doors), simulando operações de rede ou banco de dados.

### 3. Sincronização com `join()`
Demonstra como criar dependências de forma não bloqueante. As tarefas de instalação "suspendem" sua execução chamando `brickJob.join()`, aguardando que a fundação esteja pronta antes de prosseguir, sem travar a interface do usuário.

### 4. Concorrência Estruturada e Falhas
O projeto trata a `CancellationException` de forma especial para fins didáticos:
- Quando uma coroutine é cancelada, verificamos a sua `cause`. 
- Se a causa for um erro vindo de outra coroutine (uma "irmã"), a UI exibe "Sibling failed", demonstrando visualmente como a falha de um componente interrompe todo o grupo.

---

## 🖥️ Como a UI visualiza as Coroutines

Para tornar o "invisível" visível, a interface utiliza:

### Estado Reativo (`tasks`)
Uma lista de objetos `ConstructionTask` em um `mutableStateOf`. Cada tarefa possui um `Status` (Enum) e um valor de `progress`. Quando a coroutine atualiza esses valores através da função `updateTask`, o Compose redesenha a tela instantaneamente.

### Callbacks de Progresso
As funções suspensas (`order` e `perform`) não são "caixas pretas". Elas aceitam lambdas que a coroutine executa periodicamente para notificar a UI:
```kotlin
onProgress = { progress -> updateTask(id, Status.RUNNING, progress) }
```

### Feedback Visual Dinâmico
- **Cores**: Azul (Rodando), Verde (Sucesso), Laranja (Cancelado manual) e Vermelho (Falha/Propagação).
- **Indicadores**: Barras de progresso (`LinearProgressIndicator`) que acompanham o `delay` simulado dentro das funções suspensas.

---

## 🚀 Experimentos Sugeridos para o Aluno

1. **Caminho Feliz**: Clique em "Start" e observe Janelas e Portas sendo pedidas simultaneamente, mas aguardando a conclusão dos "Bricks" para iniciar a instalação.
2. **Cancelamento Manual**: Clique no ícone (X) de uma tarefa em execução e veja como ela para individualmente sem derrubar o projeto.
3. **Simulação de Falha**: Clique no ícone (⚠️) de uma tarefa. Observe a rapidez com que a Concorrência Estruturada cancela todas as tarefas vinculadas e como as tarefas "irmãs" reagem à falha.
