package colorweaver;

import colorweaver.tools.StringKit;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.IntSet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;

import static colorweaver.PaletteReducer.oklabCarefulMetric;

/**
 * Created by Tommy Ettinger on 1/30/2020.
 */
public class ColorizerPreviewOklab extends ApplicationAdapter {
	public static final int[][] CUBE = {
		{4,4,4,4,4,4,4,0,0,4,4,4,4,4,4,4,},
		{4,4,4,4,4,0,0,3,3,0,0,4,4,4,4,4,},
		{4,4,4,0,0,3,3,3,3,3,3,0,0,4,4,4,},
		{4,0,0,3,3,3,3,3,3,3,3,3,3,0,0,4,},
		{0,3,3,3,3,3,3,3,3,3,3,3,3,3,3,0,},
		{0,2,2,3,3,3,3,3,3,3,3,3,3,1,1,0,},
		{0,2,2,2,2,3,3,3,3,3,3,1,1,1,1,0,},
		{0,2,2,2,2,2,2,3,3,1,1,1,1,1,1,0,},
		{0,2,2,2,2,2,2,2,1,1,1,1,1,1,1,0,},
		{0,2,2,2,2,2,2,2,1,1,1,1,1,1,1,0,},
		{0,2,2,2,2,2,2,2,1,1,1,1,1,1,1,0,},
		{0,2,2,2,2,2,2,2,1,1,1,1,1,1,1,0,},
		{4,0,0,2,2,2,2,2,1,1,1,1,1,0,0,4,},
		{4,4,4,0,0,2,2,2,1,1,1,0,0,4,4,4,},
		{4,4,4,4,4,0,0,2,1,0,0,4,4,4,4,4,},
		{4,4,4,4,4,4,4,0,0,4,4,4,4,4,4,4,},
	};
	public static final int[][] BALL = {
		{4,4,4,4,4,4,0,0,0,0,4,4,4,4,4,4,},
		{4,4,4,4,0,0,0,0,0,0,0,0,4,4,4,4,},
		{4,4,4,0,0,0,2,2,2,2,0,0,0,4,4,4,},
		{4,4,0,0,2,2,3,3,2,2,2,2,0,0,4,4,},
		{4,0,0,2,2,3,3,3,3,2,2,2,2,0,0,4,},
		{4,0,0,2,2,3,3,3,3,2,2,2,2,0,0,4,},
		{0,0,2,2,2,2,3,3,2,2,2,2,2,2,0,0,},
		{0,0,2,2,2,2,2,2,2,2,2,2,2,1,0,0,},
		{0,0,2,2,2,2,2,2,2,2,2,2,1,1,0,0,},
		{0,0,1,1,2,2,2,2,2,2,2,1,1,1,0,0,},
		{4,0,0,1,1,2,2,2,2,1,1,1,1,0,0,4,},
		{4,0,0,1,1,1,1,1,1,1,1,1,1,0,0,4,},
		{4,4,0,0,1,1,1,1,1,1,1,1,0,0,4,4,},
		{4,4,4,0,0,0,1,1,1,1,0,0,0,4,4,4,},
		{4,4,4,4,0,0,0,0,0,0,0,0,4,4,4,4,},
		{4,4,4,4,4,4,0,0,0,0,4,4,4,4,4,4,},
	};
	public static int[][] SHAPE = BALL;
	private Pixmap cubePix;
	private Texture[] cubeTextures;
	private Colorizer colorizer;
	private ArrayList<Integer> mixingPalette;
	private int[] palette;
	private MutantBatch batch;
	private long state = 1234567898765431L;
	private float nextCurvedFloat ()
	{
		return (((state = (state << 29 | state >>> 35) * 0xAC564B05L) * 0x818102004182A025L >> 42)
		+ ((state = (state << 29 | state >>> 35) * 0xAC564B05L) * 0x818102004182A025L >> 42)
		+ ((state = (state << 29 | state >>> 35) * 0xAC564B05L) * 0x818102004182A025L >> 42)
		+ ((state = (state << 29 | state >>> 35) * 0xAC564B05L) * 0x818102004182A025L >> 42)) * 0x1p-24f;
	}


	private static float hue(final int color) {
		final float r = (color >>> 24       ) * 0x1.010102p-8f;
		final float g = (color >>> 16 & 0xFF) * 0x1.010102p-8f;
		final float b = (color >>>  8 & 0xFF) * 0x1.010102p-8f;
		final float min = Math.min(Math.min(r, g), b);   //Min. value of RGB
		final float max = Math.max(Math.max(r, g), b);   //Max value of RGB
		final float delta = max - min;                   //Delta RGB value

		if ( delta < 0.1f )                     //This is mostly gray, not much chroma...
		{
			return -100 + max * 0.01f;
		}
		else                                    //Chromatic data...
		{
			final float rDelta = (((max - r) / 6f) + (delta * 0.5f)) / delta;
			final float gDelta = (((max - g) / 6f) + (delta * 0.5f)) / delta;
			final float bDelta = (((max - b) / 6f) + (delta * 0.5f)) / delta;

			if      (r == max) return (1f + bDelta - gDelta)             - (int)(1f + bDelta - gDelta)            ;
			else if (g == max) return (1f + (1f / 3f) + rDelta - bDelta) - (int)(1f + (1f / 3f) + rDelta - bDelta);
			else               return (1f + (2f / 3f) + gDelta - rDelta) - (int)(1f + (2f / 3f) + gDelta - rDelta);
		}
	}
	
	private static double roughBrightness(int color)
	{
		return PaletteReducer.OKLAB[0][PaletteReducer.shrink(color)];
	}

	public static final Comparator<Integer> hueComparator = new Comparator<Integer>() {
		public int compare (Integer o1, Integer o2) {
			return Float.compare(hue(o1), hue(o2));
		}
	};

	private static final Comparator<Integer> lightnessComparator = new Comparator<Integer>() {
		public int compare (Integer o1, Integer o2) {
			if(o1 == 0) return -1;
			if(o2 == 0) return 1;
			return Double.compare(roughBrightness(o1), roughBrightness(o2));
		}
	};

	public int[] lloyd(int[] palette) {
		PaletteReducer pr = new PaletteReducer(palette, oklabCarefulMetric);
		double[][] centroids = new double[4][palette.length];
		byte[] pm = pr.paletteMapping;
		int index, mix;
		double count;
		for (int i = 0; i < 0x8000; i++) {
			index = pm[i] & 0xFF;
			centroids[0][index] += (i >>> 10);
			centroids[1][index] += (i >>> 5 & 0x1F);
			centroids[2][index] += (i & 0x1F);
			centroids[3][index]++;
		}
		mixingPalette.clear();
		for (int i = 0; i < 16; i++) {
			mixingPalette.add(palette[i]);
		}
		for (int i = 16; i < palette.length; i++) {
			if (palette[i] == 0)
			{
				mixingPalette.add(0, 0);
				continue;
			}
			count = centroids[3][i];
			if(count == 0) System.out.printf("Omitting color with no volume: %08X\n", palette[i]);
			mix =     MathUtils.clamp((int)(centroids[0][i] / count + 0.5f), 0, 31) << 10
					| MathUtils.clamp((int)(centroids[1][i] / count + 0.5f), 0, 31) << 5
					| MathUtils.clamp((int)(centroids[2][i] / count + 0.5f), 0, 31);
			mixingPalette.add(PaletteReducer.stretch(mix));
		}
		mixPalette(false, true);
		return this.palette;
	}

	public int[] lloydCentral(int[] palette) {
		PaletteReducer pr = new PaletteReducer(palette, oklabCarefulMetric);
		double[][] centroids = new double[4][palette.length];
		byte[] pm = pr.paletteMapping;
		int index;
        double count;
		double[][] oklabPalette = new double[palette.length][3];
		for (int i = 1; i < palette.length; i++) {
			PaletteReducer.fillOklab(oklabPalette[i], (palette[i] >>> 24)/255.0, (palette[i] >>> 16 & 255)/255.0, (palette[i] >>> 8 & 255)/255.0);
		}
		double[] ok = new double[3];
		for (int i = 0; i < 0x8000; i++) {
			index = pm[i] & 0xFF;
			PaletteReducer.fillOklab(ok,
					(i >>> 10) / 31.0,
					(i >>> 5 & 0x1F) / 31.0,
					(i & 0x1F) / 31.0);
			centroids[0][index] += ok[0];
			centroids[1][index] += ok[1];
			centroids[2][index] += ok[2];
			centroids[3][index]++;
		}
		state = Arrays.hashCode(palette);
		mixingPalette.clear();
		mixingPalette.add(palette[0]);
		for (int i = 1; i < palette.length; i++) {
//			if (palette[i] == 0)
//			{
//				mixingPalette.add(0, 0);
//				continue;
//			}
			count = centroids[3][i];
			if(count == 0 || oklabPalette[i][1] * oklabPalette[i][1] + oklabPalette[i][2] * oklabPalette[i][2] < 0x1p-13)
				mixingPalette.add(palette[i]);
			else
				mixingPalette.add(PaletteReducer.oklabToRGB(centroids[0][i] / count,
					centroids[1][i] / count,
					centroids[2][i] / count));
		}
		mixPalette(false, true);
		/*
		Collections.sort(mixingPalette, hueComparator);
		palette = new int[mixingPalette.size()];
		for (int i = 0; i < palette.length; i++) {
			palette[i] = mixingPalette.get(i);
		}
		 */
		return this.palette;
	}

	private int[] emphasize (int[] palette) {
		int rd = 1, gd = 1, bd = 1;
		for (int i = 0; i < palette.length; i++) {
			int color = palette[i];
			if((color & 0x80) == 0)
				continue;
			rd = Math.max(Math.abs((color >>> 23 & 0x1FE) - 255), rd);
			gd = Math.max(Math.abs((color >>> 15 & 0x1FE) - 255), gd);
			bd = Math.max(Math.abs((color >>> 7  & 0x1FE) - 255), bd);
		}
		for (int i = 0; i < palette.length; i++) {
			int color = palette[i];
			if((color & 0x80) == 0)
				continue;
			int r = ((color >>> 23 & 0x1FE) - 255) * 255 / rd + 255 >>> 1;
			int g = ((color >>> 15 & 0x1FE) - 255) * 255 / gd + 255 >>> 1;
			int b = ((color >>> 7  & 0x1FE) - 255) * 255 / bd + 255 >>> 1;
			palette[i] = r << 24 | g << 16 | b << 8 | 0xFF;
		}
		return palette;
	}
	
	public int[] modify(int[] palette, float saturation, float brightness, float jiggle) {
		mixingPalette.clear();
		for (int i = 0; i < palette.length; i++) {
			if (palette[i] == 0)
			{
				mixingPalette.add(0, 0);
				continue;
			}
			float c = FloatColorTools.floatGet(palette[i]);
			int ic = FloatColorTools.floatToInt(FloatColorTools.toEditedFloat(c, nextCurvedFloat() * jiggle, saturation + nextCurvedFloat() * jiggle,
				brightness + nextCurvedFloat() * jiggle, 0f));
			//System.out.printf("0x%08X -> 0x%08X\n", palette[i], ic);
			mixingPalette.add(ic);
		}
		mixPalette(true);
//		Collections.sort(mixingPalette, hueComparator);
//		for (int i = 0; i < palette.length; i++) {
//			palette[i] = mixingPalette.get(i);
//		}
		return palette;
	}

	public int[] distribute(int[] palette) {
		mixingPalette.clear();
		int count = palette.length - 1;
		for (int i = 0; i < palette.length; i++) {
			if (palette[i] == 0)
			{
				mixingPalette.add(0, 0);
				count--;
				continue;
			}
			mixingPalette.add(palette[i]);
		}
		Collections.sort(mixingPalette, lightnessComparator);
		float lightness = 0f, inc = 1f / count;
		int rgba;
		Color color = new Color();
		for (int i = 0; i < palette.length; i++) {
			if((rgba = mixingPalette.get(i)) == 0)
			{
				continue;
			}
			color.set(rgba);
			float hue = NamedColor.hue(color);
			float sat = NamedColor.saturation(color);
			color.fromHsv(hue * 360f, sat, (float)Math.cbrt(lightness));
			lightness += inc;
			mixingPalette.set(i, Color.rgba8888(color));
		}
		Collections.sort(mixingPalette, hueComparator);
		for (int i = 0; i < palette.length; i++) {
			palette[i] = mixingPalette.get(i);
		}
		return palette;
	}

	public void loadPalette(String name) {
		try {
			String text = Gdx.files.absolute(name).readString();
			int start = 0, end = 6, len = text.length();
			int gap = (text.charAt(7) == '\n') ? 8 : 7;
			int sz = ((len + 2) / gap);
			for (int i = 0; i < sz; i++) {
				mixingPalette.add(StringKit.intFromHex(text, start, end) << 8 | 0xFF);
				start += gap;
				end += gap;
			}
		} catch (GdxRuntimeException e) {
			e.printStackTrace();
		}
	}
	
	public void mixPalette (boolean doRemove){
		mixPalette(doRemove, true);
	}
	public void mixPalette (boolean doRemove, boolean doSort){
		IntSet removalSet = new IntSet(16);
		int size = mixingPalette.size();
		for (int i = 0; i < size; i++) {
			for (int j = i + 1; j < size; j++) {
				if(((mixingPalette.get(i) & 255) > 0 && (mixingPalette.get(j) & 255) > 0) && PaletteReducer.oklabCarefulMetric.difference(mixingPalette.get(i), mixingPalette.get(j)) <= 100) {
					if (doRemove) {
						removalSet.add(i);
						removalSet.add(j);
						System.out.printf("Combined 0x%08X and 0x%08X\n", mixingPalette.get(i), mixingPalette.get(j));
						mixingPalette.add(Coloring.mixEvenly(mixingPalette.get(i), mixingPalette.get(j)));
					}
					else {
						System.out.printf("0x%08X and 0x%08X are very close!\n", mixingPalette.get(i), mixingPalette.get(j));
					}
				}
			}
		}
		if(doRemove) {
			IntArray removalIndices = removalSet.iterator().toArray();
			removalIndices.sort();
			for (int i = removalIndices.size - 1; i >= 0; i--) {
				mixingPalette.remove(removalIndices.get(i));
			}
		}

		if(doSort) {
			mixingPalette.sort(hueComparator);
		}
		palette = new int[mixingPalette.size()];
		for (int i = 0; i < palette.length; i++) {
			palette[i] = mixingPalette.get(i);
		}
		mixingPalette.clear();
		StringBuilder sb = new StringBuilder(palette.length * 12);
		StringKit.appendHex(sb.append("0x"), palette[0]);
		for (int i = 1; i < palette.length; i++) {
			if((i & 15) == 0)
				StringKit.appendHex(sb.append(",\n0x"), palette[i]);
			else
				StringKit.appendHex(sb.append(", 0x"), palette[i]);
		}
		System.out.println(sb);
		System.out.println(palette.length + " colors used.");
		colorizer = Colorizer.arbitraryOklabColorizer(palette);
		cubePix = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
		cubeTextures = new Texture[palette.length];
		for (int i = 0; i < palette.length; i++) {
			cubeTextures[i] = new Texture(16, 16, Pixmap.Format.RGBA8888);
		}
		int idx = 0;
		if(palette[0] == 0)
		{
			System.out.println("\n0x00, 0x00, 0x00, 0x00,");
			idx++;
		}
		for (; idx < palette.length; idx++) {
			System.out.printf("0x%02X, 0x%02X, 0x%02X, 0x%02X,\n", colorizer.colorize((byte)idx, -2), colorizer.colorize((byte)idx, -1), idx, colorizer.colorize((byte)idx, 1));
		}

	}

	public void create () {
		palette =
//				new int[217];
//		for (int pr = 0, pIndex = 1; pr < 6; pr++) {
//			for (int pg = 0; pg < 6; pg++) {
//				for (int pb = 0; pb < 6; pb++) {
//					palette[pIndex++] = pr * 0x33000000 + pg * 0x330000 + pb * 0x3300 | 0xFF;
//				}
//			}
//		}
				Coloring.YAM4;
		mixingPalette = new ArrayList<>(256);
		for (int i = 0; i < palette.length; i++) {
			mixingPalette.add(palette[i]);
		}
		mixPalette(false, false);
		batch = new MutantBatch();
		Gdx.input.setInputProcessor(new InputAdapter() {
			public boolean keyUp(int keycode) {
				switch (keycode) {
					case Input.Keys.UNKNOWN: // to avoid PrintScreen triggering an event
					case Input.Keys.SHIFT_LEFT:
					case Input.Keys.SHIFT_RIGHT:
					case Input.Keys.CONTROL_LEFT:
					case Input.Keys.CONTROL_RIGHT:
					case Input.Keys.ALT_LEFT:
					case Input.Keys.ALT_RIGHT:
						break;
					case Input.Keys.Q:
					case Input.Keys.ESCAPE:
						Gdx.app.exit();
						break;
					case Input.Keys.S:
						SHAPE = (SHAPE == CUBE) ? BALL : CUBE;
						break;
					case Input.Keys.LEFT:
						modify(palette, -0.1f, 0f, 0f);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.RIGHT:
						modify(palette, 0.1f, 0f, 0f);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.UP:
						modify(palette, 0f, 0.1f, 0f);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.DOWN:
						modify(palette, 0f, -0.1f, 0f);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.J:
						modify(palette, 0f, 0f, 0.1f);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.D:
						palette = distribute(palette);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.L:
						palette = lloyd(palette);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.C:
						palette = lloydCentral(palette);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					case Input.Keys.E:
						emphasize(palette);
						colorizer = Colorizer.arbitraryOklabColorizer(palette);
						break;
					default:
						StringBuilder sb = new StringBuilder(palette.length * 12);
						StringKit.appendHex(sb.append("0x"), palette[0]);
						for (int i = 1; i < palette.length; i++) {
							if ((i & 15) == 0)
								StringKit.appendHex(sb.append(",\n0x"), palette[i]);
							else
								StringKit.appendHex(sb.append(", 0x"), palette[i]);
						}
						System.out.println(sb);
						System.out.println(palette.length + " colors used.");
				}
				Gdx.graphics.requestRendering();
				return true;
			}
		});
		Gdx.graphics.setContinuousRendering(false);
		Gdx.graphics.requestRendering();
	}

	public void render () {
		if(cubePix == null) return;
		Gdx.gl.glClearColor(0, 0, 0, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
		batch.begin();
		for (int i = 0; i < palette.length; i++) {
			if(palette[i] == 0) continue;
			for (int x = 0; x < 16; x++) {
				for (int y = 0; y < 16; y++) {						
					cubePix.drawPixel(x, y, colorizer.dimmer(SHAPE[y][x] & 3, (byte)i));
				}
			}
			cubeTextures[i].draw(cubePix, 0, 0);
			batch.draw(cubeTextures[i], (i - 1 & 15) << 4, 240 - (i - 1 & -16), 16, 16);
		}
		batch.end();
	}

	public void resize (int width, int height) {
	}

	public static void main(String[] arg) {
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setTitle("Palette Reducer");
		config.setWindowedMode(16 * 16, 16 * 16);
		config.setIdleFPS(10);
		config.useVsync(true);
		final ColorizerPreviewOklab app = new ColorizerPreviewOklab();
		config.setWindowListener(new Lwjgl3WindowAdapter() {
			@Override
			public void filesDropped(String[] files) {
				if (files != null && files.length > 0) {
					app.mixingPalette.add(0);
					for (int i = 0; i < files.length; i++) {
						if (files[i].endsWith(".hex"))
							app.loadPalette(files[i]);
					}
					app.mixPalette(true, false);
					Gdx.graphics.requestRendering();
				}
			}
		});

		new Lwjgl3Application(app, config);
	}

}