package com.barganhe.speech;

import com.barganhe.region.RegionalDialect;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Falas prontas para momentos previsíveis. A IA não precisa escrevê-las e o áudio de cada
 * uma é gerado uma vez só e guardado. Os textos não citam itens nem números, para repetirem.
 */
public final class Lines {

    public enum Situation {
        SEM_OFICIO_SAUDACAO("Ah, oi. Estava só olhando as nuvens.",
                "Olá! Hoje não tenho nada para fazer, pode falar.",
                "Opa. Veio puxar conversa?",
                "Oi, vizinho. Que dia comprido, hein?",
                "E aí? Eu estava contando as galinhas.",
                "Olá. Se procura alguém ocupado, não sou eu."),
        SEM_OFICIO_DESCONFIADO("Ih, é você. Não quero confusão.",
                "Fica aí que eu escuto daqui.",
                "Ouvi falar de você. O que quer comigo?",
                "Não tenho nada que você possa levar."),
        SEM_OFICIO_PAPO("Sei lá. O que você acha?",
                "Pois é. A vida na vila é assim.",
                "Hum. Nunca tinha pensado nisso.",
                "Ontem um gato me olhou torto.",
                "Dizem que vem chuva. Ou não.",
                "Continue, não tenho pressa nenhuma.",
                "O sino tocou cedo hoje, reparou?"),
        SEM_OFICIO_COMO_VAI("Vou levando. Ainda procuro um ofício.",
                "Bem. Dormi até o sol ficar alto.",
                "Meio à toa, para ser sincero.",
                "Tudo em paz, sem zumbi na porta."),
        SEM_OFICIO_QUEM("Sou só um morador da vila.",
                "Ainda estou descobrindo o que quero ser.",
                "Ninguém importante. Moro por aqui.",
                "Sou o que cuida de olhar o movimento."),
        SEM_OFICIO_ELOGIO("Sério? Ninguém nunca me diz isso.",
                "Obrigado! Ganhei o dia.",
                "Gentil da sua parte.",
                "Assim eu até fico animado."),
        SEM_OFICIO_OBRIGADO("De nada. Não fiz nada mesmo.",
                "Disponha, tempo eu tenho.",
                "Imagina."),
        SEM_OFICIO_PEDIDO("Eu não vendo nada, não. Estou sem ofício.",
                "Comigo não tem negócio. Procure quem trabalha.",
                "Se eu tivesse um ofício, a gente conversava.",
                "Não tenho mercadoria, só conversa."),
        SEM_OFICIO_IRRITADO("Ei, calma. Eu só estava aqui.",
                "Que pressa é essa?",
                "Assim eu vou para casa."),
        SEM_OFICIO_OFENDIDO("Não precisava disso.",
                "Que grosseria! Eu não te fiz nada.",
                "Vou contar para o golem."),
        SEM_OFICIO_AMEACA("Não tenho medo de você!",
                "Não tenho nada, e de você não corro.",
                "Vem, então. Quero ver.",
                "Vai ameaçar outro, que aqui não cola."),
        SEM_OFICIO_ASSALTO("Assalto? Eu não tenho um tostão! Socorro!",
                "Socorro! Estão assaltando um desocupado!",
                "Meus bolsos estão vazios! Socorro!"),
        SEM_OFICIO_DESPEDIDA("Tchau. Vou voltar a olhar as nuvens.",
                "Até mais. Aparece para conversar.",
                "Vai lá. Eu fico por aqui.",
                "Cuidado por aí."),
        SEM_OFICIO_NAO_ENTENDI("Hein? Não entendi nada.",
                "Pode repetir? Eu estava distraído.",
                "Como é que é?"),
        SEM_OFICIO_REPETIDO("Isso você já falou.",
                "De novo? Tá bom, ouvi.",
                "Repetindo assim eu decoro."),
        OI("Ei!", "Oi!", "E aí?", "Opa!", "Olá!"),
        OI_SECO("Hum.", "O que foi?", "Fala."),
        OI_BRAVO("Que merda você quer?", "Ah, não, esse filho da puta.", "Fala logo, porra.",
                "Vai se foder. O que é?",
                "Lá vem a praga.",
                "Não tinha ninguém melhor para aparecer?",
                "Desembucha, que meu dia estava bom.",
                "Ih, o encosto voltou."),
        XINGA_AGRESSAO("Ai! Vai se foder!", "Tá maluco, porra?!", "Filho da puta, isso dói!",
                "Vai tomar no cu!", "Seu desgraçado, sai de perto de mim!",
                "Ai, meu nariz, seu animal!",
                "Bateu por quê, infeliz?",
                "Cacete, que ódio!",
                "Encosta de novo pra você ver!",
                "Para com isso, seu doido!"),
        VENDA("Negócio fechado! Volte sempre.", "Boa compra! Até a próxima.", "Feito. Faça bom proveito.",
                "Obrigado pela preferência!", "Fechado! Cuide bem disso."),
        VENDA_BRAVO("Pegou? Então some, porra.", "Tá pago. Agora vai à merda.", "Leva essa merda e não volta.",
                "Pronto, agora some da minha frente.",
                "Levou? Já vai tarde.",
                "Toma e não me aparece tão cedo."),
        DISFARCE_OK("Bah, por que não disse antes? Conterrâneo tem preço de conterrâneo!",
                "Tchê, é dos nossos! Chega mais, piá.",
                "Capaz! Um gaúcho por aqui? Então a conversa é outra."),
        DISFARCE_CAIU("Gaúcho coisa nenhuma! Tentou me enganar, seu tanso?",
                "Bah, esse sotaque não é daqui. Mentiroso!",
                "Peguei a farsa, tchê. Agora ficou mais caro."),
        ASSUNTO("Vai ficar aí parado? Tenho coisa boa hoje.",
                "Sabe o que eu notei? Ninguém pede desconto com educação.",
                "Está procurando alguma coisa em especial?",
                "Ouviu falar? Andam vendo creepers perto da vila.",
                "Se quiser, a gente pode conversar sobre o preço.",
                "O dia está fraco de freguês. Aproveite."),
        SEM_OFICIO_ASSUNTO("Sabia que o sino tocou sozinho ontem?",
                "Você viu o gato preto perto do poço?",
                "Estou pensando em arrumar o que fazer. Alguma ideia?",
                "Dizem que vem chuva. Você acha?",
                "Faz tempo que não aparece gente nova por aqui."),
        SAUDACAO("Opa, chegue mais. O que vai querer hoje?",
                "Olá! Dê uma olhada nas minhas mercadorias.",
                "Pois não? Hoje tem coisa boa.",
                "Bom te ver. Vamos negociar?",
                "Seja bem-vindo à minha banca.",
                "Chegou em boa hora, tem novidade.",
                "E aí, viajante, veio comprar?",
                "Pode olhar sem pressa.",
                "Que bom um freguês! Diga lá.",
                "Entre, entre. Do que precisa?"),
        SAUDACAO_BAIXA_HONRA("Você de novo? Fala logo e vaza.",
                "Estou de olho em você. O que quer?",
                "Nem pense em gracinha. Diga.",
                "Cliente é cliente, mas eu não confio em você.",
                "Tira a mão das minhas coisas e fala.",
                "Ouvi falar de você. Coisa boa não foi.",
                "Rápido, antes que eu chame o golem.",
                "Se veio causar problema, pode ir embora."),
        SAUDACAO_FORASTEIRO("Forasteiro. Diga o que quer e siga caminho.",
                "Não te conheço. Fala.",
                "Gente de fora paga o preço de fora.",
                "Por aqui a gente não gosta de surpresa. O que quer?",
                "De onde você saiu? Seja breve.",
                "Compre o que precisa e não demore."),
        CUMPRIMENTO("Olá, olá! Vamos aos negócios?",
                "Salve! Em que posso ajudar?",
                "Tudo na paz. O que vai levar?",
                "Oi! Fique à vontade.",
                "Bom te ver por aqui.",
                "Saudações! Tem esmeralda aí?"),
        COMO_VAI("Vou indo. Vendendo pouco, mas vivo.",
                "Tudo certo, só o joelho que reclama.",
                "Melhor agora que apareceu freguês.",
                "Dormi bem e nenhum zumbi bateu na porta.",
                "Na correria de sempre. E você, vai comprar?",
                "Se vender hoje, fico ótimo."),
        QUEM_E("Sou comerciante da vila, ora.",
                "Só um villager honesto tentando ganhar a vida.",
                "Meu negócio é vender. Meu nome é o de menos.",
                "Sou quem tem o que você precisa.",
                "Moro aqui desde que me entendo por gente."),
        ESTOQUE("Olhe a tela de trocas, está tudo lá.",
                "Tenho do bom e do melhor. Dê uma olhada.",
                "O que tenho está na banca, pode conferir.",
                "Abra as trocas e veja com seus olhos.",
                "Mercadoria fresca! Veja as ofertas."),
        PRECO("O preço está na tela, sem segredo.",
                "Preço justo, pode conferir nas trocas.",
                "Depende. Você é bom de conversa?",
                "Está marcado. Mas conversando a gente vê.",
                "Nem caro, nem barato. Na medida."),
        AGRADECIMENTO("De nada! Volte sempre.",
                "Eu que agradeço a preferência.",
                "Disponha, freguês.",
                "Imagina, foi um prazer.",
                "Gente educada é outra coisa."),
        NAO_ENTENDI("Como é? Não entendi direito.",
                "Fale de novo, que meu ouvido não é dos melhores.",
                "Hein? Repete aí.",
                "Não peguei essa. Diga de outro jeito.",
                "O galo cantou bem na hora. Pode repetir?",
                "Perdi o fio da conversa. Fala outra vez?",
                "Com essa eu me enrolei. Quer falar de troca?",
                "Não ouvi direito. Era desconto que você queria?"),
        REPETIDO("Você já disse isso.",
                "De novo essa conversa?",
                "Repetir não abaixa preço.",
                "Já ouvi. Tem argumento novo?",
                "Parece papagaio, hein?"),
        NEUTRO("Hum. E o que mais?",
                "Sei. Vai levar alguma coisa?",
                "Certo. Pode falar.",
                "Estou ouvindo.",
                "Entendi. E então?",
                "Pois é. Vamos negociar?",
                "Ah, é? Continue.",
                "Interessante. Me conte mais.",
                "Hum, é mesmo? E depois?",
                "Se quiser ver as ofertas, é só abrir.",
                "Gosto de prosa. Continue."),
        AGRADADO("Está bem, faço um precinho melhor.",
                "Como você pediu com jeito, eu abaixo um pouco.",
                "Fechado, dou um descontinho.",
                "Vá lá, hoje estou de bom humor.",
                "Só porque é você, fica mais em conta.",
                "Tá certo, tiro um pouquinho.",
                "Não espalhe, mas vou baratear.",
                "Pedindo assim, não tem como negar.",
                "Abaixei. Minha família vai brigar comigo."),
        ELOGIO("Ah, assim você me deixa sem graça. Toma um desconto.",
                "Gentileza gera desconto. Ficou mais barato.",
                "Você tem bom gosto! Faço um preço melhor.",
                "Elogio desses merece um abatimento.",
                "Bondade sua. Vou caprichar no preço."),
        COMPRA_GRANDE("Levando bastante, o preço cai.",
                "Freguês de quantidade tem tratamento especial.",
                "Aí sim! Para volume eu faço mais barato.",
                "Se vai comprar muito, eu abaixo.",
                "Negócio grande, desconto na hora."),
        HISTORIA("Puxa, que aperto. Vou te ajudar no preço.",
                "Também já passei por isso. Fica mais barato.",
                "Você me amoleceu o coração. Abaixei.",
                "Está bem, não vou te deixar na mão.",
                "Que história! Toma um desconto."),
        CONVENCIDO("Gostei da conversa. Você ganhou um desconto!",
                "Essa me convenceu. Abaixo o preço.",
                "Negócio bom para os dois. Feito!",
                "Você sabe negociar, hein? Fechado.",
                "Não tenho como discordar. Ficou mais barato.",
                "Argumento forte! Preço novo para você."),
        RECLAMACAO("Caro? Qualidade custa esmeralda.",
                "Se achou caro, tente fabricar.",
                "Meu preço é honesto, viu?",
                "Não está caro, sua bolsa é que está leve.",
                "Reclamar é de graça, a mercadoria não."),
        NO_LIMITE("Já está no menor preço que consigo.",
                "Mais barato que isso eu pago para vender.",
                "Daqui não desce mais.",
                "Esse é meu limite, freguês.",
                "Se abaixar mais, fecho a banca."),
        IRRITADO("Assim você me irrita. O preço subiu.",
                "Chega de insistir. Ficou mais caro.",
                "Não abusa da minha paciência.",
                "Pressa e grosseria custam caro. Aumentei.",
                "Continue assim que o preço sobe mais."),
        OFENDIDO("Me respeite! Agora vai pagar mais caro.",
                "Que boca suja! O preço subiu.",
                "Ofendeu, pagou. Ficou mais caro.",
                "Minha mãe não me criou para ouvir isso. Aumentei.",
                "Para você, agora é outro preço."),
        FECHADO("Por hoje o preço está fechado.",
                "Já conversamos demais. Volte amanhã.",
                "Não mexo mais no preço hoje.",
                "A banca da conversa fechou. Só compra.",
                "Amanhã a gente negocia de novo."),
        AMEACA_RECUSA("Você acha que me assusta? Não abaixo nada.",
                "Com isso aí? Nem vem.",
                "Não tenho medo de você.",
                "Já vi galinha mais brava.",
                "Pode latir, o preço é o mesmo.",
                "Vem, então! Quero ver.",
                "Encosta em mim e a vila inteira fica sabendo.",
                "Já encarei saqueador pior que você.",
                "Abaixa essa bola, forasteiro.",
                "Ameaça comigo não cola."),
        ASSALTO("Socorro! É um assalto!",
                "Daqui você não leva nada! Socorro!",
                "Golem! Cadê você quando eu preciso?",
                "Alguém me ajude! Ladrão!",
                "Nem pensar! Socorro!"),
        ASSALTO_ENTREGA("Toma, leva tudo! Só não me machuque!",
                "Está tudo aí! Me deixa ir!",
                "Pega! Pega tudo! Socorro!",
                "Leva o que quiser! Eu vou embora!",
                "É tudo o que eu tenho! Socorro!"),
        FIADO_DADO("Vou confiar em você. Leve agora e pague depois.",
                "Pode levar fiado, mas não me esqueça.",
                "Anotei no caderninho. Não demore a pagar.",
                "Leva. Confio na sua palavra.",
                "Fiado feito. Olhe o prazo."),
        FIADO_SEM_HONRA("Fiado? Para você, não.",
                "Ainda não confio tanto em você.",
                "Só à vista, meu caro.",
                "Primeiro mostre que é de confiança.",
                "Fiado só amanhã."),
        FIADO_FORASTEIRO("Fiado para forasteiro? Nunca.",
                "Gente de fora paga na hora.",
                "Não te conheço para vender fiado."),
        FIADO_DIVIDA_ABERTA("Primeiro pague o que já deve.",
                "Você ainda está no meu caderninho. Pague antes.",
                "Uma dívida de cada vez."),
        FIADO_SEM_ESTOQUE("Disso eu não tenho para fiar agora.",
                "Estou sem estoque para fiado.",
                "Acabou. Volte depois que eu repor."),
        FIADO_QUAL("Fiado de quê? Diga o que você quer levar.",
                "Posso fiar. Qual mercadoria você quer?",
                "Certo, mas qual coisa vai levar?"),
        PAGO("Conta paga! Gente honesta assim dá gosto.",
                "Recebido. Risquei do caderninho.",
                "Obrigado por cumprir a palavra.",
                "Pagou direitinho. Pode voltar sempre.",
                "Essa vila precisa de mais gente como você."),
        PAGAR_SEM_ITENS("Está faltando coisa aí. Traga tudo.",
                "Isso não paga a dívida. Volte com o resto.",
                "Conte de novo, está faltando."),
        PAGAR_SEM_DIVIDA("Você não me deve nada.",
                "Não tem nada seu no meu caderninho.",
                "Pagar o quê? Está tudo em dia."),
        COBRANCA("Seu fiado está atrasado! Pague antes de pedir qualquer coisa.",
                "Cadê o meu pagamento? O prazo já passou.",
                "Sem desconto para caloteiro. Pague o que deve.",
                "Eu confiei em você. Pague o atrasado."),
        PENSANDO("Hmmm.",
                "Hmmmm...",
                "Huuum..."),
        DESCULPA("Que isso, está tudo certo.",
                "Sem problema. Já passou.",
                "Desculpas aceitas. Vamos em frente.",
                "Gente que pede desculpa eu respeito.",
                "Tudo bem. Todo mundo tem um dia ruim."),
        DESCULPA_BRAVO("Desculpa não conserta o que você fez.",
                "Hum. Vou pensar se acredito.",
                "Agora pede desculpa, né?",
                "Está bem. Mas estou de olho em você.",
                "Desculpa é fácil. Quero ver melhorar.",
                "Aceito, mas não esqueço tão cedo."),
        PORQUE_BRAVO("Porque sua fama chegou antes de você.",
                "Ainda pergunta? Lembra do que você aprontou?",
                "Porque você não é flor que se cheire.",
                "Toda a vila sabe o que você andou fazendo.",
                "Faça coisa boa por aqui e eu mudo o tom.",
                "Porque confiança se perde rápido e volta devagar.",
                "Depois do que você fez, queria um abraço?"),
        PORQUE_CALMO("Bravo, eu? Estou na paz.",
                "Não estou nervoso, não. É o meu jeito.",
                "Que nada. Hoje acordei bem.",
                "Nervoso fico quando vejo creeper.",
                "Impressão sua. Está tudo tranquilo."),
        PAQUERA("Ih, assim eu fico vermelho até o nariz.",
                "Sou um villager sério. Mas pode continuar.",
                "Meu coração já é das esmeraldas.",
                "Que ousadia! Nem me pagou um bolo ainda.",
                "Calma lá, a gente mal se conhece.",
                "Namorar? Minha mãe quer me apresentar primeiro.",
                "Você diz isso para todo villager, confessa.",
                "Fico lisonjeado. O golem está com ciúmes."),
        PAQUERA_BRAVO("Depois de tudo que você fez? Nem vem.",
                "Guarde o charme. Comigo não cola.",
                "Prefiro namorar um zumbi.",
                "Sai para lá com esse papo."),
        ORIENTACAO("Disso cuido eu. Na vila, cada um ama quem quiser.",
                "Amor é amor, vizinho. Mas minha vida é particular.",
                "Curioso, hein? Gosto de quem me trata bem.",
                "Isso não é ofensa nem da sua conta.",
                "Meu coração é reservado. Próxima pergunta."),
        CASADO("Solteiro. Meu nariz assusta os pretendentes.",
                "Casado com o serviço, dizem.",
                "Filhos? Só se aparecer cama e pão sobrando.",
                "Isso é história longa e envolve um pão."),
        IDADE("Idade eu não conto. Conto dias de jogo.",
                "Velho o bastante para lembrar da primeira esmeralda.",
                "Nasci ontem? Às vezes parece.",
                "Mais velho que aquele poço ali."),
        NARIZ("Meu nariz é um charme de família.",
                "É para sentir cheiro de encrenca de longe.",
                "Grande? Proporcional à sabedoria.",
                "Cuidado com o que fala do meu nariz."),
        BRACOS("Braço cruzado é elegância.",
                "Se eu descruzar, a vila se assusta.",
                "É assim que um villager pensa melhor.",
                "Nunca perguntei. Nasci assim."),
        ROBO("Robô? Eu sou de carne, osso e nariz.",
                "Sou tão real quanto a sua picareta.",
                "Que conversa estranha. Hmm é coisa de gente.",
                "Se eu fosse programado, saberia contar piada."),
        PIADA("Por que o creeper não faz amigos? Ele explode de ciúmes.",
                "O esqueleto não briga com ninguém. Falta estômago.",
                "Por que o enderman some? Não gosta que encarem.",
                "O que o zumbi disse? Nada que se entenda."),
        ESMERALDA("Esmeralda brilha, não apodrece e cabe no bolso.",
                "Porque pão vence e esmeralda não.",
                "Sem esmeralda a vila para. É tradição.",
                "Verde é a cor da felicidade, ora."),
        MEDO("Zumbi de noite, admito que dá um frio.",
                "Creeper. Aquele silêncio me arrepia.",
                "Saqueador com estandarte é o pior.",
                "Medo? Só quando a tocha apaga."),
        GOLEM("O golem é nosso guardião. Não mexa com ele.",
                "Aquele grandão já me deu uma flor.",
                "Com o golem por perto, durmo tranquilo.",
                "Ele fala pouco e bate muito."),
        FUTEBOL("Torço para o time que não perde esmeralda.",
                "Aqui a gente só joga bola de neve.",
                "Futebol? Meus braços cruzados não ajudam.",
                "Sou da Vila Esmeralda, claro."),
        POLITICA("Política eu não discuto, dá briga na vila.",
                "Aqui quem manda é o sino.",
                "Se o golem se candidatar, a gente conversa.",
                "Melhor mudar de assunto, vizinho."),
        COMIDA("Pão quentinho ganha de qualquer coisa.",
                "Gosto de cenoura, batata e beterraba.",
                "Bolo, mas só em dia de festa.",
                "Comida crua não é comigo."),
        SONHO("Sonho com uma casa sem goteira.",
                "Queria ver o mar um dia.",
                "Meu sonho é uma noite sem zumbi.",
                "Juntar um bloco inteiro de esmeralda."),
        MORADIA("Moro ali, na casa que ainda tem porta.",
                "Por aqui mesmo, perto do sino.",
                "Minha cama é meu reino.",
                "Não dou endereço para qualquer um."),
        OFERTA("Vai querer comprar alguma coisa?",
                "E então, vai levar algo ou não?",
                "Quer fazer uma troca?",
                "Vai querer alguma coisa hoje?",
                "Vamos negociar ou você só veio olhar?",
                "Posso separar alguma coisa para você?"),
        ACEITOU("Ótimo! Abra as trocas e escolha.",
                "Assim que eu gosto. Pode escolher.",
                "Fique à vontade, está tudo na banca.",
                "Boa! Veja as ofertas."),
        RECUSOU("Então dá licença, que eu tenho o que fazer.",
                "Sem compra, sem papo. Vou indo.",
                "Tudo bem. Vou cuidar da minha vida.",
                "Só olhando? Então olhe sozinho.",
                "Fica para a próxima. Até mais."),
        INVASAO("Invasão! Corram para dentro!",
                "Socorro! Os saqueadores chegaram!",
                "Toquem o sino! Toquem o sino!",
                "Fechem as portas! Estão vindo!",
                "Ai, minha nossa, eles têm machado!",
                "Alguém chame o golem!",
                "Minhas esmeraldas! Escondam tudo!",
                "Para casa, todo mundo!",
                "Eu sou novo demais para isso!",
                "Pelo amor de tudo, ajudem a gente!"),
        INVASAO_VITORIA("Eles fugiram! A vila está salva!",
                "Acabou! Ainda estou tremendo.",
                "Vencemos! Toquem o sino de alegria!",
                "Ufa. Pensei que era o nosso fim."),
        CLIMA("Tempo bom para plantar.",
                "Se chover, eu entro. Nariz molhado não dá.",
                "Céu limpo. Só não gosto quando escurece.",
                "Frio ou calor, a banca não fecha."),
        DIA("O dia está rendendo. E o seu?",
                "Acordei, trabalhei e não vi creeper. Ótimo dia.",
                "Um dia de cada vez, vizinho.",
                "Já tive dias piores. Hoje está bom."),
        TRABALHO("Meu serviço é cuidar da vila e fazer hmm.",
                "Trabalho duro, do sino até o sol cair.",
                "Cada um tem seu ofício. O meu dá calo.",
                "Se não trabalhar, não tem pão."),
        NOVIDADE("Dizem que viram um enderman perto do rio.",
                "A novidade é que o golem aprendeu a dar flor.",
                "Ouvi falar de saqueadores rondando por aí.",
                "Nasceu mais um villager. A vila está crescendo."),
        LUGAR("Você está na melhor vila que existe.",
                "Aqui é a vila. Ali o poço, acolá o sino.",
                "Siga o sino que você acha o centro.",
                "Se anoitecer, procure uma porta."),
        AMIZADE("Amizade se constrói. Comece não quebrando nada.",
                "Pode ser. Amigo meu ganha bom dia todo dia.",
                "Vamos devagar, mas gostei da ideia.",
                "Quem protege a vila já é meio amigo."),
        PERGUNTA("Boa pergunta. Essa eu não sei responder.",
                "Vou pensar e te conto outro dia.",
                "Disso eu não entendo. Pergunte de outro jeito.",
                "Sei lá. Nunca saí da vila.",
                "Quem deve saber é o bibliotecário."),
        INVASAO_CALMA("Shh! Fica quieto, que eles escutam.",
                "Silêncio! Não faz barulho.",
                "Fala baixo. Tem gente lá fora.",
                "Ninguém se mexe.",
                "Apaga essa tocha e fica quietinho.",
                "Será que já foram?",
                "Ainda estou ouvindo passos.",
                "Não sai daqui por enquanto."),
        INVASAO_ABATE("Isso! Um a menos!",
                "Boa! Menos um para incomodar.",
                "Acertou em cheio!",
                "Toma, saqueador!",
                "Continua que está dando certo!",
                "Esse não volta mais.",
                "Que golpe bonito!",
                "Vai, vai, pega os outros!"),
        DESPEDIDA("Até mais. Volte sempre.",
                "Vai com calma por aí.",
                "Falou! Até a próxima.",
                "Cuidado com os creepers no caminho.",
                "Volte antes de escurecer.",
                "Passe bem, freguês.");

        public final List<String> variants;

        Situation(String... variants) {
            this.variants = List.of(variants);
        }
    }

    private static final Map<String, List<String>> PROFESSION_GREETINGS = Map.ofEntries(
            Map.entry("farmer", List.of("Colhido hoje cedo! O que vai querer?", "A safra foi boa. Chegue mais.")),
            Map.entry("librarian", List.of("Silêncio, por favor. Procura um livro?", "Conhecimento tem preço. Qual você quer?")),
            Map.entry("weaponsmith", List.of("Lâmina afiada é o que não falta. Diga.", "Precisa se defender? Veio ao lugar certo.")),
            Map.entry("armorer", List.of("Armadura boa salva a pele. O que precisa?", "Acabei de tirar da bigorna.")),
            Map.entry("toolsmith", List.of("Ferramenta que não quebra à toa. Veja.", "Picareta, machado, o que vai ser?")),
            Map.entry("cleric", List.of("Que a sorte te acompanhe. Busca algo raro?", "Minhas poções e pós são puros.")),
            Map.entry("fisherman", List.of("Peixe fresco, pescado agora!", "O rio foi generoso hoje.")),
            Map.entry("butcher", List.of("Carne da boa! Quanto vai levar?", "Acabou de sair do defumador.")),
            Map.entry("shepherd", List.of("Lã macia de todas as cores.", "Minhas ovelhas capricharam.")),
            Map.entry("fletcher", List.of("Flechas retinhas, é só escolher.", "Arco novo e flecha afiada.")),
            Map.entry("leatherworker", List.of("Couro curtido no capricho.", "Precisa de couro ou de sela?")),
            Map.entry("mason", List.of("Pedra talhada a mão. O que vai construir?", "Tijolo bom segura casa por anos.")),
            Map.entry("cartographer", List.of("Vai explorar? Tenho mapas.", "O mundo é grande. Leve um mapa.")));

    /** Bordões que podem vir antes da fala. Cada um é gravado à parte e juntado na hora. */
    private static final Map<RegionalDialect.Region, List<String>> BEFORE = Map.of(
            RegionalDialect.Region.JUNGLE, List.of("Égua!", "Égua, mano!", "Olha já!"),
            RegionalDialect.Region.DESERT, List.of("Oxente!", "Oxe, meu rei!", "Eita preula!"),
            RegionalDialect.Region.SAVANNA, List.of("Rensga!", "Ô, trem bão!", "Ara!"),
            RegionalDialect.Region.PLAINS, List.of("Uai!", "Ô, parceiro!", "Ô, Zé!", "Ô, tio!", "Uai, sô!", "Aí, mano!"),
            RegionalDialect.Region.TAIGA, List.of("Bah!", "Bah, tchê!", "Capaz!"));

    /** Bordões que podem fechar a fala. */
    private static final Map<RegionalDialect.Region, List<String>> AFTER = Map.of(
            RegionalDialect.Region.JUNGLE, List.of("Tu é doido!", "Te mete!"),
            RegionalDialect.Region.DESERT, List.of("Visse?", "Meu rei!", "Arretado!"),
            RegionalDialect.Region.SAVANNA, List.of("Bão demais da conta!", "Moço do céu!"),
            RegionalDialect.Region.PLAINS, List.of("Sô!", "Tá ligado?", "Viu, parceiro?", "Falou, tio!", "Que trem!"),
            RegionalDialect.Region.TAIGA, List.of("Tchê!", "Mas bah!"));

    public static final List<String> PREFIXES = flatten(BEFORE);
    public static final List<String> SUFFIXES = flatten(AFTER);

    private static List<String> flatten(Map<RegionalDialect.Region, List<String>> map) {
        return map.values().stream().flatMap(List::stream).sorted().toList();
    }

    /** Falas inteiras no jeito de cada região, sorteadas metade das vezes. */
    private static final Map<RegionalDialect.Region, Map<Situation, List<String>>> LOCAL = Map.ofEntries(
            Map.entry(RegionalDialect.Region.PLAINS, Map.ofEntries(
                    Map.entry(Situation.OI, List.of("Uai, oi!", "Ô, parceiro!", "E aí, tio?", "Fala, Zé!", "Opa, sô!")),
                    Map.entry(Situation.SAUDACAO, List.of("Uai, chega mais, parceiro! Vai querer o quê?", "Ô, Zé, hoje tem trem bão na banca, sô.", "Fala, tio! Chegou na hora, tá ligado?", "Opa, meu parceiro! Bora fazer um rolo?")),
                    Map.entry(Situation.OFERTA, List.of("Uai, vai levar um trem ou não vai, sô?", "E aí, parceiro, vai querer alguma coisa?", "Ô, tio, bora fechar um negócio, tá ligado?")),
                    Map.entry(Situation.ASSUNTO, List.of("Uai, sô, ficou mudo? Proseia comigo.", "Cê viu o trem que apareceu perto do poço, Zé?", "Tá ligado que o pão daqui é o melhor, né, parceiro?")),
                    Map.entry(Situation.NEUTRO, List.of("Uai, e que mais, sô?", "Pode crer, parceiro. Manda o resto.", "Sei como é, Zé. E aí?")),
                    Map.entry(Situation.DESPEDIDA, List.of("Falou, parceiro! Vai na fé.", "Inté, sô! Volta pra tomar um café.", "É nóis, tio. Aparece aí, tá ligado?")),
                    Map.entry(Situation.VENDA, List.of("Fechou, parceiro! Trem bão esse, viu?", "É isso, tio! Negócio feito, tá ligado?")),
                    Map.entry(Situation.SEM_OFICIO_SAUDACAO, List.of("Uai, sô, tô aqui de bobeira.", "E aí, parceiro? Tô só de boa na praça.")),
                    Map.entry(Situation.SEM_OFICIO_PAPO, List.of("Uai, sei não, sô.", "Pode crer, parceiro. A vida é um trem doido.")))),
            Map.entry(RegionalDialect.Region.DESERT, Map.ofEntries(
                    Map.entry(Situation.OI, List.of("Oxe, oi!", "Diga, meu rei!")),
                    Map.entry(Situation.SAUDACAO, List.of("Oxente, chegue mais, meu rei! Vai querer o quê?")),
                    Map.entry(Situation.OFERTA, List.of("E aí, meu rei, vai levar alguma coisinha, visse?")),
                    Map.entry(Situation.DESPEDIDA, List.of("Vá pela sombra, meu rei.")))),
            Map.entry(RegionalDialect.Region.SAVANNA, Map.ofEntries(
                    Map.entry(Situation.OI, List.of("Opa, moço!", "Bão?")),
                    Map.entry(Situation.SAUDACAO, List.of("Bão demais? Chega pra cá, que tem coisa boa.")),
                    Map.entry(Situation.OFERTA, List.of("Vai carcar uma comprinha hoje, moço?")),
                    Map.entry(Situation.DESPEDIDA, List.of("Vai com Deus, moço. Vou pegar o beco.")))),
            Map.entry(RegionalDialect.Region.JUNGLE, Map.ofEntries(
                    Map.entry(Situation.OI, List.of("Égua, oi!", "Fala, mana!")),
                    Map.entry(Situation.SAUDACAO, List.of("Égua, chega mais! Tem coisa de rocha hoje.")),
                    Map.entry(Situation.OFERTA, List.of("Vai levar ou tu vai ficar só de bubuia?")),
                    Map.entry(Situation.DESPEDIDA, List.of("Vai pela sombra, que o sol tá de rachar.")))),
            Map.entry(RegionalDialect.Region.TAIGA, Map.ofEntries(
                    Map.entry(Situation.OI, List.of("Bah, oi!", "Fala, vivente!")),
                    Map.entry(Situation.SAUDACAO, List.of("Bah, chega mais, vivente. O que tu quer?")),
                    Map.entry(Situation.OFERTA, List.of("Vai comprar alguma coisa ou só veio matear, tchê?")),
                    Map.entry(Situation.DESPEDIDA, List.of("Te cuida, piá. Capaz que neve.")))));

    static List<String> localLines() {
        return LOCAL.values().stream().flatMap(map -> map.values().stream()).flatMap(List::stream).sorted().toList();
    }

    /** O villager acabou de perguntar se o jogador quer comprar? */
    public static boolean isOffer(String line) {
        if (Situation.OFERTA.variants.stream().anyMatch(line::contains)) return true;
        return LOCAL.values().stream().flatMap(map -> map.getOrDefault(Situation.OFERTA, List.of()).stream())
                .anyMatch(line::contains);
    }

    static List<String> professionGreetings() {
        return PROFESSION_GREETINGS.values().stream().flatMap(List::stream).sorted().toList();
    }

    /** Metade das vezes o cumprimento fala do ofício. */
    public static String greeting(String profession, RegionalDialect.Region region, Random random) {
        List<String> own = PROFESSION_GREETINGS.get(profession);
        if (own != null && random.nextBoolean()) {
            return decorate(recent("oficio " + profession).pick(own, random), region, random);
        }
        return pick(Situation.SAUDACAO, region, random);
    }

    /** A resposta pronta para o papo, ou null se o assunto não for papo. Nenhuma fala de venda: serve a todos. */
    public static Situation chat(Topic topic, boolean angry) {
        if (!topic.isChat()) return null;
        return switch (topic) {
            case DESCULPA -> angry ? Situation.DESCULPA_BRAVO : Situation.DESCULPA;
            case PORQUE_BRAVO -> angry ? Situation.PORQUE_BRAVO : Situation.PORQUE_CALMO;
            case PAQUERA -> angry ? Situation.PAQUERA_BRAVO : Situation.PAQUERA;
            default -> Situation.valueOf(topic.name());
        };
    }

    /** Desempregados e bobos não vendem nada. */
    public static boolean isJobless(String profession) {
        return profession.equals("none") || profession.equals("nitwit");
    }

    /** Quais falas têm voz. Sem como gerar áudio, só elas são sorteadas, para o villager não ficar mudo. */
    private static volatile Predicate<String> voiced = line -> true;

    public static void onlyVoiced(Predicate<String> test) {
        voiced = test;
    }

    /** Há pelo menos uma fala desta situação que pode ser ouvida? */
    public static boolean hasVoice(Situation situation) {
        return situation.variants.stream().anyMatch(voiced);
    }

    /** As que têm voz, ou todas se nenhuma tiver. */
    private static List<String> audible(List<String> lines) {
        List<String> some = lines.stream().filter(voiced).toList();
        return some.isEmpty() ? lines : some;
    }

    public static String pick(Situation situation, RegionalDialect.Region region, Random random) {
        RegionalDialect.Region accent = accent(region);
        List<String> local = accent == null ? null : LOCAL.getOrDefault(accent, Map.of()).get(situation);
        if (local != null && random.nextBoolean()) {
            return recent(accent + " " + situation).pick(audible(local), random);
        }
        String line = recent(situation.name()).pick(audible(situation.variants), random);
        // O "oi" fica curto e o "hmmm" fica puro.
        return switch (situation) {
            case OI, OI_SECO, OI_BRAVO, PENSANDO -> line;
            default -> decorate(line, region, random);
        };
    }

    /** A vila gaúcha fala como a taiga. */
    private static RegionalDialect.Region accent(RegionalDialect.Region region) {
        return region == RegionalDialect.Region.GAUCHO ? RegionalDialect.Region.TAIGA : region;
    }

    /** Na maioria das vezes, um bordão da região antes ou depois. */
    private static String decorate(String line, RegionalDialect.Region region, Random random) {
        RegionalDialect.Region accent = accent(region);
        if (accent == null || !BEFORE.containsKey(accent)) return line;
        int roll = random.nextInt(100);
        if (roll < 40) return recent("antes " + accent).pick(BEFORE.get(accent), random) + " " + line;
        if (roll < 75) return line + " " + recent("depois " + accent).pick(AFTER.get(accent), random);
        return line;
    }

    private static Recent recent(String key) {
        return RECENT.computeIfAbsent(key, k -> new Recent());
    }

    private static final Map<String, Recent> RECENT = new ConcurrentHashMap<>();

    private Lines() {}
}
