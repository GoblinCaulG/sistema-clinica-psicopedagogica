/* Jogo digital: Memória das Cores (jogo01) - habilidade: atenção.
   Encontrar os pares de cartas da mesma cor. O resultado vai para o campo "Resultado". */
(function () {
    const area = document.getElementById('jogo');
    const campoResultado = document.getElementById('resultado');
    const cores = [
        { nome: 'verde', cor: '#8fb996' }, { nome: 'azul', cor: '#8ab4d6' }, { nome: 'amarelo', cor: '#f2d27a' },
        { nome: 'rosa', cor: '#eeb4c3' }, { nome: 'lilás', cor: '#c3b1e1' }, { nome: 'laranja', cor: '#f4b183' }
    ];
    let primeira = null, bloqueado = false, pares = 0, tentativas = 0, inicio = null;

    function embaralhar(lista) {
        for (let i = lista.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            [lista[i], lista[j]] = [lista[j], lista[i]];
        }
        return lista;
    }

    function tempo() {
        const s = Math.round((Date.now() - inicio) / 1000);
        return Math.floor(s / 60) + ' min ' + (s % 60) + ' s';
    }

    function iniciar() {
        primeira = null; bloqueado = false; pares = 0; tentativas = 0; inicio = Date.now();
        area.innerHTML = '<p class="jogo-instrucao">Encontre as cartas da mesma cor</p>' +
            '<div class="jogo-grade" id="grade"></div><p class="jogo-placar" id="placar">Pares: 0 de 6 · Tentativas: 0</p>';
        const grade = document.getElementById('grade');
        embaralhar(cores.concat(cores).map(c => Object.assign({}, c))).forEach(c => {
            const carta = document.createElement('button');
            carta.type = 'button';
            carta.className = 'carta';
            carta.setAttribute('aria-label', 'Carta virada');
            carta.dataset.cor = c.cor;
            carta.dataset.nome = c.nome;
            carta.addEventListener('click', () => virar(carta));
            grade.appendChild(carta);
        });
    }

    function virar(carta) {
        if (bloqueado || carta.classList.contains('virada')) return;
        carta.classList.add('virada');
        carta.style.backgroundColor = carta.dataset.cor;
        carta.setAttribute('aria-label', carta.dataset.nome);
        if (!primeira) { primeira = carta; return; }
        tentativas++;
        if (primeira.dataset.cor === carta.dataset.cor) {
            primeira.classList.add('par'); carta.classList.add('par');
            pares++; primeira = null;
            atualizar();
            if (pares === cores.length) terminar();
        } else {
            bloqueado = true;
            const anterior = primeira; primeira = null;
            setTimeout(() => {
                [anterior, carta].forEach(c => { c.classList.remove('virada'); c.style.backgroundColor = '#fff'; c.setAttribute('aria-label', 'Carta virada'); });
                bloqueado = false;
                atualizar();
            }, 900);
        }
        atualizar();
    }

    function atualizar() {
        document.getElementById('placar').textContent = 'Pares: ' + pares + ' de ' + cores.length + ' · Tentativas: ' + tentativas;
    }

    function terminar() {
        const resultado = cores.length + ' pares encontrados em ' + tentativas + ' tentativas (' + tempo() + ')';
        campoResultado.value = resultado;
        area.insertAdjacentHTML('beforeend', '<p class="jogo-instrucao">Muito bem! ♥ ' + resultado + '</p>' +
            '<button type="button" class="btn secundario" id="denovo">Jogar de novo</button>');
        document.getElementById('denovo').addEventListener('click', iniciar);
    }

    iniciar();
})();
