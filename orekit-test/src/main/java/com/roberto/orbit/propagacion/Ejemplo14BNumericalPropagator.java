
package com.roberto.orbit.propagacion;

import java.util.Locale;

import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;

import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.NewtonianAttraction;
import org.orekit.forces.gravity.ThirdBodyAttraction;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.radiation.IsotropicRadiationSingleCoefficient;
import org.orekit.forces.radiation.SolarRadiationPressure;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.SimpleExponentialAtmosphere;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.OrbitType;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import com.roberto.orbit.util.OrekitConfig;

public class Ejemplo14BNumericalPropagator {

	public static void main(String[] args) {

		// 1. Inicializar Orekit
		OrekitConfig.inicializar();

		// 2. Fecha y sistemas de referencia
		TimeScale utc = TimeScalesFactory.getUTC();

		AbsoluteDate fechaInicial = new AbsoluteDate(2024, 1, 1, 12, 0, 0.0, utc);

		Frame eme2000 = FramesFactory.getEME2000();
		Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);

		// 3. Orbita inicial
		double mu = Constants.WGS84_EARTH_MU;

		double a = 10_000_000.0;
		double e = 0.3;
		double i = Math.toRadians(51.6);

		KeplerianOrbit orbitaInicial = new KeplerianOrbit(a, e, i, 0.0, 0.0, 0.0, PositionAngleType.TRUE, eme2000,
				fechaInicial, mu);

		// 4. Caracteristicas del satelite
		double masa = 1000.0; // kg
		double area = 20.0; // m2
		double cr = 1.2;
		double cd = 2.2;

		// 5. Fechas de comparacion
		AbsoluteDate fecha1h = fechaInicial.shiftedBy(3600.0);
		AbsoluteDate fecha7d = fechaInicial.shiftedBy(7 * 86400.0);

		// Referencias keplerianas para ambos instantes
		Vector3D rKepler1h = orbitaInicial.shiftedBy(3600.0).getPosition();

		Vector3D rKepler7d = orbitaInicial.shiftedBy(7 * 86400.0).getPosition();

		// 6. Almacenamiento de resultados
		Vector3D[] posiciones1h = new Vector3D[6];
		Vector3D[] posiciones7d = new Vector3D[6];
		Vector3D[] velocidades1h = new Vector3D[6];
		Vector3D[] velocidades7d = new Vector3D[6];

		double[] semiejes7d = new double[6];
		double[] raan7d = new double[6];

		String[] nombres = { "Central", "Central + J2", "+ Sol", "+ Luna", "+ Radiacion solar",
				"+ Resistencia atmosferica" };

		// 7. Ejecutar seis simulaciones
		for (int caso = 0; caso < 6; caso++) {

			// Cada caso comienza con un nuevo integrador
			double[][] tolerancias = NumericalPropagator.tolerances(0.001, orbitaInicial, OrbitType.CARTESIAN);

			DormandPrince853Integrator integrador = new DormandPrince853Integrator(0.001, 30.0, tolerancias[0],
					tolerancias[1]);

			NumericalPropagator propagador = new NumericalPropagator(integrador);

			propagador.setOrbitType(OrbitType.CARTESIAN);

			propagador.setInitialState(new SpacecraftState(orbitaInicial, masa));

			// Fuerza central: presente en todos los casos
			propagador.addForceModel(new NewtonianAttraction(mu));

			// Caso 2 en adelante: perturbacion J2
			if (caso >= 1) {
				propagador.addForceModel(
						new HolmesFeatherstoneAttractionModel(itrf, GravityFieldFactory.getNormalizedProvider(2, 0)));
			}

			// Caso 3 en adelante: gravedad solar
			if (caso >= 2) {
				propagador.addForceModel(new ThirdBodyAttraction(CelestialBodyFactory.getSun()));
			}

			// Caso 4 en adelante: gravedad lunar
			if (caso >= 3) {
				propagador.addForceModel(new ThirdBodyAttraction(CelestialBodyFactory.getMoon()));
			}

			// Modelo terrestre para radiacion y atmosfera
			if (caso >= 4) {

				OneAxisEllipsoid tierra = new OneAxisEllipsoid(Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
						Constants.WGS84_EARTH_FLATTENING, itrf);

				// Caso 5 en adelante: radiacion solar
				IsotropicRadiationSingleCoefficient superficie = new IsotropicRadiationSingleCoefficient(area, cr);

				propagador.addForceModel(new SolarRadiationPressure(CelestialBodyFactory.getSun(), tierra, superficie));

				// Caso 6: resistencia atmosferica
				if (caso >= 5) {

					Atmosphere atmosfera = new SimpleExponentialAtmosphere(tierra, 4.0e-13, 700000.0, 88667.0);

					IsotropicDrag superficieDrag = new IsotropicDrag(area, cd);

					propagador.addForceModel(new DragForce(atmosfera, superficieDrag));
				}
			}

			// 8. Propagacion a una hora
			SpacecraftState estado1h = propagador.propagate(fecha1h);

			posiciones1h[caso] = estado1h.getPosition();

			velocidades1h[caso] = estado1h.getPVCoordinates().getVelocity();

			// 9. Propagacion a siete dias
			SpacecraftState estado7d = propagador.propagate(fecha7d);

			posiciones7d[caso] = estado7d.getPosition();

			velocidades7d[caso] = estado7d.getPVCoordinates().getVelocity();

			KeplerianOrbit orbita7d = new KeplerianOrbit(estado7d.getOrbit());

			semiejes7d[caso] = orbita7d.getA() / 1000.0;

			raan7d[caso] = Math.toDegrees(orbita7d.getRightAscensionOfAscendingNode());

			System.out.println("Simulacion " + (caso + 1) + " completada: " + nombres[caso]);
		}

		// 10. Tabla comparativa con Kepler
		System.out.println();
		System.out.println("COMPARACION CON ORBITA KEPLERIANA");
		System.out.println("-----------------------------------------");

		System.out.printf(Locale.US, "%-27s %14s %14s%n", "Modelo", "Error 1h km", "Error 7d km");

		for (int caso = 0; caso < 6; caso++) {

			double error1h = Vector3D.distance(posiciones1h[caso], rKepler1h) / 1000.0;

			double error7d = Vector3D.distance(posiciones7d[caso], rKepler7d) / 1000.0;

			System.out.printf(Locale.US, "%-27s %14.6f %14.6f%n", nombres[caso], error1h, error7d);
		}

		// 11. Efecto incremental de cada fuerza
		System.out.println();
		System.out.println("EFECTO DE ANADIR CADA PERTURBACION");
		System.out.println("-----------------------------------------");

		System.out.printf(Locale.US, "%-27s %14s %14s%n", "Fuerza anadida", "Delta r 7d km", "Delta v 7d m/s");

		for (int caso = 1; caso < 6; caso++) {

			double diferenciaPosicion = Vector3D.distance(posiciones7d[caso], posiciones7d[caso - 1]) / 1000.0;

			double diferenciaVelocidad = Vector3D.distance(velocidades7d[caso], velocidades7d[caso - 1]);

			System.out.printf(Locale.US, "%-27s %14.6f %14.6f%n", nombres[caso], diferenciaPosicion,
					diferenciaVelocidad);
		}

		// 12. Elementos orbitales al cabo de 7 dias
		System.out.println();
		System.out.println("ELEMENTOS ORBITALES TRAS SIETE DIAS");
		System.out.println("-----------------------------------------");

		System.out.printf(Locale.US, "%-27s %14s %14s%n", "Modelo", "a (km)", "RAAN (grados)");

		for (int caso = 0; caso < 6; caso++) {

			System.out.printf(Locale.US, "%-27s %14.6f %14.6f%n", nombres[caso], semiejes7d[caso], raan7d[caso]);
		}
	}
}
