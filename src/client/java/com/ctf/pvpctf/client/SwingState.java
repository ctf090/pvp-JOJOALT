package com.ctf.pvpctf.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Guarda se o último golpe foi dado com a espada carregada.
 * Quando o golpe acontece, o jogo zera a carga. Por isso olhamos
 * a carga do tick anterior para saber se estava cheia.
 */
public final class SwingState {
	private static float lastScale = 1.0F;
	public static boolean charged = false;

	// Relógio próprio da animação da espada (independe do golpe do jogo).
	public static final float BASE_SECONDS = 0.45F;   // clique único
	public static final float MIN_SECONDS = 0.18F;    // limite mínimo nos cliques rápidos
	public static final float COMBO_FACTOR = 0.8F;    // cada clique rápido encurta a duração
	// Modo ícone: a espada é desenhada de frente, como o ícone do inventário.
	public static final boolean ICON_MODE = true;
	public static final float ICON_SCALE = 0.25F;         // tamanho do ícone
	public static final float ICON_BASE_X = 0.0F;         // posição base (+ direita)
	public static final float ICON_BASE_Y = 0.20F;        // posição base (+ cima)
	public static final float ICON_TILT_DEGREES = 30.0F;  // inclinação base (+ = ponta mais para cima)
	public static final float ICON_PIVOT_X = -0.3F;       // ponto fixo do giro (cabo), em unidades do ícone
	public static final float ICON_PIVOT_Y = -0.3F;
	// Finalização (golpe de espada que mata): recua, gira, quica e volta à pose base. Só visual.
	public static final float FINISH_RECOIL_DEGREES = 15.0F;  // recuo para trás (contrário ao giro)
	public static final float FINISH_SPIN_DEGREES = 360.0F;   // giro no plano da tela (+ anti-horário, - horário)
	public static final float FINISH_BOUNCE_DEGREES = 10.0F;  // quique no fim do giro
	public static final float FINISH_RECOIL_SECONDS = 0.12F;
	public static final float FINISH_SPIN_SECONDS = 0.22F;    // giro bem rápido
	public static final float FINISH_BOUNCE_SECONDS = 0.20F;
	public static final float FINISH_FAST_SPEED = 3.0F;       // velocidade se você clicar durante a finalização
	public static final float FINISH_WINDOW_SECONDS = 1.0F;   // tempo para confirmar a morte depois do golpe
    // Acerto (golpe que acerta sem matar): tremida curta que some até zero. Só visual.
    public static final float HIT_ANGLE_DEGREES = 6.0F;   // balanço máximo para cada lado (em Z)
    public static final float HIT_SECONDS = 0.10F;        // duração total (100 ms)
    public static final float HIT_SHAKES = 3.0F;          // quantidade de balanços completos
    public static final float HIT_MOVE = 0.04F;           // deslocamento mínimo lateral (unidades do ícone)
    private static boolean hitting = false;
    private static long hitNanos = 0L;
	private static LivingEntity target;
	private static long targetNanos = 0L;
	private static boolean finishing = false;
	private static float finishTime = 0.0F;
	private static long finishLastNanos = 0L;
	private static float finishSpeed = 1.0F;
	private static float startPhase = 1.0F;
	private static long startNanos = 0L;
	private static float seconds = BASE_SECONDS;

	private SwingState() {}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(SwingState::tick);
	}

	/** Chamado a cada clique de golpe. Se já está animando, continua do ponto atual, mais rápido. */
	public static void onSwingStart() {
		if (finishing) {
			finishSpeed = FINISH_FAST_SPEED; // clique durante a finalização: termina mais rápido
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living && !living.isDeadOrDying()) {
			target = living;
			targetNanos = System.nanoTime();
                hitting = true; // acerto: recomeça a tremida do zero
                hitNanos = System.nanoTime();
		}
		float current = progress();
		if (current < 1.0F) {
			seconds = Math.max(MIN_SECONDS, seconds * COMBO_FACTOR);
			startPhase = current;
		} else {
			seconds = BASE_SECONDS;
			startPhase = 0.0F;
		}
		startNanos = System.nanoTime();
	}

	/** 0..1 enquanto a animação roda; 1 quando está parada. */
	public static float progress() {
		float p = startPhase + (System.nanoTime() - startNanos) / 1.0E9F / seconds;
		return Math.min(p, 1.0F);
	}

    public static boolean isHitting() {
        return hitting;
    }

    /** Valor da tremida, de -1 a 1, diminuindo até 0. Ao terminar, desliga e volta 0 (pose base). */
    public static float hitWave() {
        float u = (System.nanoTime() - hitNanos) / 1.0E9F / HIT_SECONDS;
        if (u >= 1.0F) {
            hitting = false;
            return 0.0F;
        }
        return (float) Math.sin(2.0 * Math.PI * HIT_SHAKES * u) * (1.0F - u);
    }

	public static boolean isFinishing() {
		return finishing;
	}

	/** Ângulo (graus, plano da tela) da finalização. Ao terminar, desliga e volta 0 (pose base). */
	public static float finishAngle() {
		long now = System.nanoTime();
		finishTime += (now - finishLastNanos) / 1.0E9F * finishSpeed;
		finishLastNanos = now;
		float total = FINISH_RECOIL_SECONDS + FINISH_SPIN_SECONDS + FINISH_BOUNCE_SECONDS;
		if (finishTime >= total) {
			finishing = false;
			return 0.0F;
		}
		float dir = Math.signum(FINISH_SPIN_DEGREES);
		float recoil = -dir * FINISH_RECOIL_DEGREES;
		float t = finishTime;
		if (t < FINISH_RECOIL_SECONDS) {
			float u = t / FINISH_RECOIL_SECONDS;
			return recoil * (1.0F - (1.0F - u) * (1.0F - u));
		}
		t -= FINISH_RECOIL_SECONDS;
		if (t < FINISH_SPIN_SECONDS) {
			float u = t / FINISH_SPIN_SECONDS;
			float e = u * u * (3.0F - 2.0F * u);
			return recoil + (FINISH_SPIN_DEGREES - recoil) * e;
		}
		t -= FINISH_SPIN_SECONDS;
		float u = t / FINISH_BOUNCE_SECONDS;
		float bump = (float) Math.sin(Math.PI * u);
		return FINISH_SPIN_DEGREES + dir * FINISH_BOUNCE_DEGREES * bump * bump;
	}

	private static void startFinish() {
        hitting = false; // a finalização substitui a tremida
		finishing = true;
		finishTime = 0.0F;
		finishLastNanos = System.nanoTime();
		finishSpeed = 1.0F;
	}

	private static void tick(Minecraft client) {
		if (client.player == null) {
			return;
		}
		if (target != null) {
			float age = (System.nanoTime() - targetNanos) / 1.0E9F;
			if (target.isDeadOrDying()) {
				startFinish();
				target = null;
			} else if (age > FINISH_WINDOW_SECONDS || target.isRemoved()) {
				target = null;
			}
		}
		float scale = client.player.getAttackStrengthScale(0.0F);
		if (scale < lastScale - 0.5F) {
			charged = lastScale >= 0.9F;
		}
		lastScale = scale;
	}
}
