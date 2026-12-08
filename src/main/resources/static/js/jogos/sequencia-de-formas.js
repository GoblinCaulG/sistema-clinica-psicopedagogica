/* Jogo digital: Sequência de Formas - habilidade: memória e raciocínio lógico.
   O sistema mostra uma sequência de formas e a criança repete na mesma ordem. */
(function () {
    const area = document.getElementById('jogo');
    const campoResultado = document.getElementById('resultado');
    const formas = [
        { simbolo: '●', nome: 'círculo' }, { simbolo: '▲', nome: 'triângulo' },
        { simbolo: '■', nome: 'quadrado' }, { simbolo: '★', nome: 'estrela' }
    ];
    const NIVEL_MAXIMO = 8;
    let sequencia = [], posicao = 0, mostrando = false, nivel = 0, erros = 0;

    function montar() {
        area.innerHTML = '<p class="jogo-instrucao" id="instrucao">Observe a sequência e repita</p>' +
            '<div class="formas" id="formas"></div><p class="jogo-placar" id="placar"></p>' +
            '<button type="button" class="btn" id="comecar">Começar</button>';
        const caixa = document.getElementById('formas');
        formas.forEach((f, i) => {
            const b = document.createElement('button');
            b.type = 'button'; b.className = 'forma'; b.textContent = f.simbolo;
            b.setAttribute('aria-label', f.nome);
            b.addEventListener('click', () => escolher(i));
            caixa.appendChild(b);
        });
        document.getElementById('comecar').addEventListener('click', () => {
            document.getElementById('comecar').style.display = 'none';
            sequencia = []; nivel = 0; erros = 0;
            proximoNivel();
        });
    }

    function botoes() { return document.querySelectorAll('#formas .forma'); }

    function proximoNivel() {
        nivel++;
        sequencia.push(Math.floor(Math.random() * formas.length));
        posicao = 0;
        placar();
        mostrar();
    }

    function mostrar() {
        mostrando = true;
        document.getElementById('instrucao').textContent = 'Observe...';
        sequencia.forEach((indice, passo) => {
            setTimeout(() => acender(indice), 900 * passo + 400);
        });
        setTimeout(() => {
            mostrando = false;
            document.getElementById('instrucao').textContent = 'Sua vez! Toque nas formas na mesma ordem';
        }, 900 * sequencia.length + 500);
    }

    function acender(indice) {
        const b = botoes()[indice];
        b.classList.add('acesa');
        setTimeout(() => b.classList.remove('acesa'), 600);
    }

    function escolher(indice) {
        if (mostrando || sequencia.length === 0) return;
        acender(indice);
        if (indice === sequencia[posicao]) {
            posicao++;
            if (posicao === sequencia.length) {
                if (nivel === NIVEL_MAXIMO) { terminar(); return; }
                document.getElementById('instrucao').textContent = 'Muito bem! ♥';
                setTimeout(proximoNivel, 900);
            }
        } else {
            erros++;
            if (erros >= 2) { terminar(); return; }
            document.getElementById('instrucao').textContent = 'Vamos tentar de novo esta sequência';
            posicao = 0;
            setTimeout(mostrar, 1000);
        }
        placar();
    }

    function placar() {
        document.getElementById('placar').textContent = 'Nível ' + nivel + ' · sequência de ' + sequencia.length + ' formas · erros: ' + erros;
    }

    function terminar() {
        const alcancado = erros >= 2 ? nivel - 1 : nivel;
        const resultado = 'Repetiu corretamente sequências de até ' + Math.max(alcancado, 0) + ' formas (' + erros + ' erro(s))';
        campoResultado.value = resultado;
        mostrando = true;
        document.getElementById('instrucao').textContent = 'Fim do jogo! ♥';
        area.insertAdjacentHTML('beforeend', '<p class="jogo-placar">' + resultado + '</p>' +
            '<button type="button" class="btn secundario" id="denovo">Jogar de novo</button>');
        document.getElementById('denovo').addEventListener('click', montar);
    }

    montar();
})();
