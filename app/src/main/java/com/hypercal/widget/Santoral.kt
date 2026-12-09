package com.hypercal.widget

import java.time.LocalDate

/** Santoral español: un nombre por día (onomástica principal). */
object Santoral {

    private val MONTHS = arrayOf(
        // Enero
        arrayOf(
            "Jesús", "Basilio", "Genoveva", "Aquilino", "Telesforo", "Reyes", "Raimundo", "Luciano",
            "Eulogio", "Agatón", "Higinio", "Nazario", "Hilario", "Benita", "Macario", "Fulgencio",
            "Antonio", "Beatriz", "Mario", "Sebastián", "Inés", "Anastasio", "Ildefonso", "Francisco",
            "Elvira", "Paula", "Ángela", "Julián", "Valero", "Martina", "Marcela",
        ),
        // Febrero
        arrayOf(
            "Cecilio", "Candelaria", "Blas", "Donato", "Águeda", "Dorotea", "Moisés", "Teodoro",
            "Apolonia", "Sotera", "Lourdes", "Eulalia", "Gilberto", "Valentín", "Severo", "Onésimo",
            "Alejo", "Simeón", "Gabino", "Eleuterio", "Damián", "Leonor", "Marta", "Sergio",
            "Cesáreo", "Néstor", "Honorio", "Rufino", "Román",
        ),
        // Marzo
        arrayOf(
            "León", "Heraclio", "Marino", "Cirilo", "Adrián", "Olegario", "Felicidad", "Juan de Dios",
            "Francisca", "Cayo", "Eutimio", "Maximiliano", "Rodrigo", "Matilde", "Luisa", "Agapito",
            "Patricio", "Salvador", "José", "Eufemia", "Filemón", "Deogracias", "Toribio", "Berta",
            "Dimas", "Dolores", "Lázaro", "Doroteo", "Jonás", "Quirino", "Amadeo",
        ),
        // Abril
        arrayOf(
            "Celso", "Ricardo", "Pancracio", "Platón", "Vicente", "Timoteo", "Epifanio", "Jenaro",
            "Demetrio", "Ezequiel", "Rocío", "Víctor", "Hermenegildo", "Tiburcio", "Anastasia", "Calixto",
            "Isidoro", "Apolonio", "Timón", "Antonino", "Anselmo", "Lucio", "Jorge", "Fidel",
            "Marcos", "Engracia", "Montserrat", "Prudencio", "Catalina", "Pío",
        ),
        // Mayo
        arrayOf(
            "Amador", "Araceli", "Alejandro", "Paulino", "Agustín", "Heliodoro", "Flavio", "Benedicto",
            "Pacomio", "Félix", "Florencio", "Nereo", "Fátima", "Matías", "Isidro", "Ascensión",
            "Pascual", "Gema", "Ivo", "Bernardino", "Secundino", "Rita", "Desiderio", "Susana",
            "Ester", "Felipe", "Julio", "Germán", "Justo", "Juana", "Visitación",
        ),
        // Junio
        arrayOf(
            "Laura", "Amelia", "Claudio", "Nicanor", "Bonifacio", "Norberto", "Roberto", "Guillermo",
            "Efrén", "Rosa", "Bernabé", "Magín", "Peregrino", "Eliseo", "Óscar", "Iván",
            "Serena", "Ismael", "Melisa", "Eugenia", "Luis", "Ángel", "Agripina", "Juan",
            "Eva", "Cristina", "Socorro", "Alicia", "Pedro", "Pablo",
        ),
        // Julio
        arrayOf(
            "María", "Humberto", "Carlota", "Anabel", "Begoña", "Isaías", "Fermín", "Edgar",
            "Gerardo", "Cristóbal", "Nuria", "Sofía", "Sara", "Camilo", "Buenaventura", "Carmen",
            "Raquel", "Federico", "Gerardo", "Irene", "Lara", "Oliverio", "Aroa", "Alba",
            "Santiago", "Ana", "Alberto", "Inocencio", "Desiré", "Álvaro", "Ignacio",
        ),
        // Agosto
        arrayOf(
            "Alfonso", "Eusebio", "Lidia", "Rubén", "Osvaldo", "Abel", "Nadia", "Domingo",
            "Justo", "Lorenzo", "Clara", "Laura", "Víctor", "Alfredo", "María", "Esteban",
            "Jacinto", "Elena", "Mariano", "Bernardo", "Graciela", "Filiberto", "Bernardo", "Bartolomé",
            "Bernardo", "César", "Mónica", "Agustín", "Sabina", "Rosa", "Ramón",
        ),
        // Septiembre
        arrayOf(
            "Arturo", "Moisés", "Gregorio", "Irma", "Victorino", "Eva", "Ángeles", "Adriana",
            "Adrián", "Rosalía", "Eugenia", "Leoncio", "Crisóstomo", "Cruz", "Dolores", "Cornelio",
            "Ariadna", "Sofía", "Jenaro", "Amelia", "Mateo", "Jonás", "Victoria", "Mercedes",
            "Eugenio", "Cosme", "Vicente", "Lorenzo", "Gabriel", "Gregorio",
        ),
        // Octubre
        arrayOf(
            "Remigio", "Ángel", "Gerardo", "Francisco de Asís", "Flora", "Bruno", "Rosario", "Brígida",
            "Dionisio", "Francisco", "Soledad", "Pilar", "Eduardo", "Calixto", "Teresa", "Florentino",
            "Mariano", "Lucas", "Laura", "Irene", "Heliodoro", "Evaristo", "Germán", "Fortunato",
            "Florencio", "Evaristo", "Gustavo", "Cirilo", "Saturnino", "Andrés", "Alonso",
        ),
        // Noviembre
        arrayOf(
            "Todos los Santos", "Tobías", "Silvia", "Carlos", "Isabel", "Leonardo", "Ernesto", "Deodato",
            "Severiano", "Modesto", "Martín", "Aurelio", "Leandro", "Serapión", "Eugenio", "Margarita",
            "Dionisio", "Román", "Crispín", "Gregorio", "Celso", "Cecilia", "Clemente", "Flora",
            "Erasmo", "Milagros", "Virgilio", "Honesto", "Saturnino", "Andrés",
        ),
        // Diciembre
        arrayOf(
            "Eloy", "Eusebio", "Javier", "Bernardo", "Dalmacio", "Emiliano", "Ambrosio", "Inmaculada",
            "Leocadia", "Loreto", "Dámaso", "Guadalupe", "Lucía", "Nicasio", "Fortunato", "Adelaida",
            "Yolanda", "Esperanza", "Darío", "Domingo", "Tomás", "Honorato", "Victoria", "Belén",
            "Natividad", "Esteban", "Fabiola", "Inocentes", "David", "Paz", "Silvestre",
        ),
    )

    /** Fiestas y advocaciones que se muestran tal cual, sin «San/Santa». */
    private val AS_IS = setOf(
        "Jesús", "Reyes", "Candelaria", "Lourdes", "Inmaculada", "Natividad", "Todos los Santos", "Cruz",
        "Visitación", "Ascensión", "Fátima", "Rocío", "Pilar", "Rosario", "Dolores", "Loreto", "Guadalupe",
        "Mercedes", "Soledad", "Socorro", "Milagros", "Esperanza", "Belén", "Paz", "Carmen", "Begoña",
        "Montserrat", "Araceli", "Ángeles", "Nuria", "Inocentes", "Salvador", "Ángel",
    )
    private val FEMALE = setOf(
        "Inés", "Beatriz", "Leonor", "Matilde", "Raquel", "Ester", "Isabel", "Desiré", "Felicidad",
    )
    private val SANTO = setOf("Domingo", "Tomás", "Toribio", "Tomé")

    fun name(date: LocalDate): String = MONTHS[date.monthValue - 1].getOrElse(date.dayOfMonth - 1) { "" }

    /** «Santa Leocadia», «San Dámaso», «Santo Tomás», «Inmaculada»… */
    fun label(date: LocalDate): String {
        val n = name(date)
        return when {
            n.isEmpty() -> ""
            n in AS_IS -> n
            n in SANTO -> "Santo $n"
            n in FEMALE || n.endsWith("a") -> "Santa $n"
            else -> "San $n"
        }
    }
}
