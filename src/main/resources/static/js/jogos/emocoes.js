/* Jogo digital: Emoções - habilidade: reconhecimento de emoções.
   A criança vê um rosto e escolhe o nome da emoção. */
(function () {
    const area = document.getElementById('jogo');
    const campoResultado = document.getElementById('resultado');
    const emocoes = [
        { rosto: '😀', nome: 'Feliz' }, { rosto: '😢', nome: 'Triste' }, { rosto: '😠', nome: 'Bravo' },
        { rosto: '😨', nome: 'Com medo' }, { rosto: '😮', nome: 'Surpreso' }, { rosto: '😴', nome: 'Com sono' }
    ];
    let rodadas = [], atual = 0, acertos = 0, respondidas = [];

    function embaralhar(lista) {
        const copia = lista.slice();
        for (let i = copia.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            [copia[i], copia[j]] = [copia[j], copia[i]];
        }
        return copia;
    }

    function iniciar() {
        rodadas = embaralhar(emocoes); atual = 0; acertos = 0; respondidas = [];
        mostrarRodada();
    }

    function mostrarRodada() {
        const e = rodadas[atual];
        const opcoes = embaralhar([e].concat(embaralhar(emocoes.filter(x => x.nome !== e.nome)).slice(0, 2)));
        area.innerHTML = '<p class="jogo-instrucao">Como este rosto está se sentindo?</p>' +
            '<div class="emocao-rosto" role="img" aria-label="rosto">' + e.rosto + '</div>' +
            '<div class="opcoes" id="opcoes"></div>' +
            '<p class="jogo-placar">Rodada ' + (atual + 1) + ' de ' + rodadas.length + ' · acertos: ' + acertos + '</p>';
        const caixa = document.getElementById('opcoes');
        opcoes.forEach(o => {
            const b = document.createElement('button');
            b.type = 'button'; b.className = 'btn secundario'; b.textContent = o.nome;
            b.addEventListener('click', () => responder(o.nome === e.nome, e.nome, b));
            caixa.appendChild(b);
        });
    }

    function responder(certo, nome, botao) {
        document.querySelectorAll('#opcoes .btn').forEach(b => b.disabled = true);
        if (certo) { acertos++; respondidas.push(nome); botao.classList.remove('secundario'); }
        setTimeout(() => {
            atual++;
            if (atual < rodadas.length) mostrarRodada(); else terminar();
        }, certo ? 700 : 1200);
    }

    function terminar() {
        const resultado = acertos + ' de ' + rodadas.length + ' emoções reconhecidas' +
            (respondidas.length ? ' (' + respondidas.join(', ') + ')' : '');
        campoResultado.value = resultado;
        area.innerHTML = '<p class="jogo-instrucao">Muito bem! ♥</p><p class="jogo-placar">' + resultado + '</p>' +
            '<button type="button" class="btn secundario" id="denovo">Jogar de novo</button>';
        document.getElementById('denovo').addEventListener('click', iniciar);
    }

    iniciar();
})();
