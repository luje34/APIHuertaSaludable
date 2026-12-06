package com.example.huertasaludable.api.config;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import com.example.huertasaludable.api.cultivo.Cultivo;
import com.example.huertasaludable.api.cultivo.CultivoRepository;
import com.example.huertasaludable.api.cultivo.EstadoCultivo;
import com.example.huertasaludable.api.sector.EstadoSector;
import com.example.huertasaludable.api.sector.Sector;
import com.example.huertasaludable.api.sector.SectorRepository;
import com.example.huertasaludable.api.usuario.Rol;
import com.example.huertasaludable.api.usuario.Usuario;
import com.example.huertasaludable.api.usuario.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DemoDataBootstrap implements ApplicationRunner {

	private final SectorRepository sectores;
	private final CultivoRepository cultivos;
	private final UsuarioRepository usuarios;
	private final PasswordEncoder passwordEncoder;
	private final boolean datosDemoHabilitados;
	private final boolean usuariosDemoHabilitados;
	private final String nombreUsuarioDemo;
	private final String emailUsuarioDemo;
	private final String tallerGrupoUsuarioDemo;
	private final String passwordUsuarioDemo;

	public DemoDataBootstrap(
			SectorRepository sectores,
			CultivoRepository cultivos,
			UsuarioRepository usuarios,
			PasswordEncoder passwordEncoder,
			@Value("${app.demo-data.enabled:true}") boolean datosDemoHabilitados,
			@Value("${app.demo-users.enabled:false}") boolean usuariosDemoHabilitados,
			@Value("${app.demo-users.name:}") String nombreUsuarioDemo,
			@Value("${app.demo-users.email:}") String emailUsuarioDemo,
			@Value("${app.demo-users.taller-grupo:}") String tallerGrupoUsuarioDemo,
			@Value("${app.demo-users.password:}") String passwordUsuarioDemo) {
		this.sectores = sectores;
		this.cultivos = cultivos;
		this.usuarios = usuarios;
		this.passwordEncoder = passwordEncoder;
		this.datosDemoHabilitados = datosDemoHabilitados;
		this.usuariosDemoHabilitados = usuariosDemoHabilitados;
		this.nombreUsuarioDemo = nombreUsuarioDemo;
		this.emailUsuarioDemo = emailUsuarioDemo;
		this.tallerGrupoUsuarioDemo = tallerGrupoUsuarioDemo;
		this.passwordUsuarioDemo = passwordUsuarioDemo;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (datosDemoHabilitados && sectores.count() == 0 && cultivos.count() == 0) {
			cargarDatosHorticolas();
		}

		if (usuariosDemoHabilitados) {
			crearUsuarioDemo();
		}
	}

	private void cargarDatosHorticolas() {
		List<Sector> sectoresDemo = sectores.saveAll(List.of(
				crearSector("HU-01", "Invernadero", "Cultivos protegidos y almácigos", "Patio norte", EstadoSector.EN_USO),
				crearSector("HU-02", "Camas de cultivo", "Camas elevadas para hortalizas de temporada", "Patio central", EstadoSector.EN_USO),
				crearSector("HU-03", "Compostaje", "Área de compost y preparación de sustrato", "Patio sur", EstadoSector.DISPONIBLE)));

		LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
		cultivos.saveAll(List.of(
				crearCultivo("Tomate cherry", "Tomates para cosecha escolar", sectoresDemo.get(0), hoy.minusDays(45), hoy.plusDays(35), 2, EstadoCultivo.EN_CRECIMIENTO),
				crearCultivo("Lechuga", "Lechugas de ciclo corto", sectoresDemo.get(1), hoy.minusDays(28), hoy.plusDays(12), 2, EstadoCultivo.EN_CRECIMIENTO),
				crearCultivo("Albahaca", "Hierbas aromáticas para el taller", sectoresDemo.get(0), hoy.minusDays(20), hoy.plusDays(30), 3, EstadoCultivo.SEMBRADO),
				crearCultivo("Zanahoria", "Siembra planificada para la próxima temporada", sectoresDemo.get(1), hoy.plusDays(7), hoy.plusDays(90), 3, EstadoCultivo.PLANIFICADO)));
	}

	private void crearUsuarioDemo() {
		if (nombreUsuarioDemo.isBlank() || emailUsuarioDemo.isBlank() || tallerGrupoUsuarioDemo.isBlank()
				|| passwordUsuarioDemo.isBlank() || passwordUsuarioDemo.length() < 10 || passwordUsuarioDemo.length() > 72) {
			throw new IllegalStateException(
					"Configure DEMO_USER_NAME, DEMO_USER_EMAIL, DEMO_USER_TALLER_GRUPO y DEMO_USER_PASSWORD (10-72 caracteres)");
		}

		String emailNormalizado = emailUsuarioDemo.trim().toLowerCase(Locale.ROOT);
		if (usuarios.existsByEmailIgnoreCase(emailNormalizado)) {
			return;
		}

		Usuario usuario = new Usuario();
		usuario.setNombre(nombreUsuarioDemo.trim());
		usuario.setEmail(emailNormalizado);
		usuario.setPassword(passwordEncoder.encode(passwordUsuarioDemo));
		usuario.setRol(Rol.COLABORADOR);
		usuario.setTallerGrupo(tallerGrupoUsuarioDemo.trim());
		usuario.setActivo(true);
		usuarios.save(usuario);
	}

	private Sector crearSector(String codigo, String nombre, String descripcion, String ubicacion, EstadoSector estado) {
		Sector sector = new Sector();
		sector.setCodigo(codigo);
		sector.setNombre(nombre);
		sector.setDescripcion(descripcion);
		sector.setUbicacion(ubicacion);
		sector.setEstado(estado);
		return sector;
	}

	private Cultivo crearCultivo(
			String nombre, String descripcion, Sector sector, LocalDate fechaSiembra,
			LocalDate fechaEstimadaCosecha, int frecuenciaRiegoDias, EstadoCultivo estado) {
		Cultivo cultivo = new Cultivo();
		cultivo.setNombre(nombre);
		cultivo.setDescripcion(descripcion);
		cultivo.setSector(sector);
		cultivo.setFechaSiembra(fechaSiembra);
		cultivo.setFechaEstimadaCosecha(fechaEstimadaCosecha);
		cultivo.setFrecuenciaRiegoDias(frecuenciaRiegoDias);
		cultivo.setEstado(estado);
		return cultivo;
	}
}