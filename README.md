



<h1>Moto Data Logging</h1>

<p align="center">

A full-stack web application built using <strong>Spring Boot</strong>, <strong>React</strong>, and <strong>PostgreSQL</strong>.

The project follows a modern client-server architecture, with a React frontend communicating with a Spring Boot REST API and PostgreSQL as the relational database.

</p>



<div style="max-width: 900px; margin: auto;">
    <video
        controls
        style="width: 100%; height: auto;"
    >
        <source src="https://github.com/user-attachments/assets/9d4ccb32-206d-41a4-9c89-e3550d59f2ee" type="video/mp4">
    </video>
</div>

<h2>🚀 Technology Stack</h2>


<h3>Hardware</h3>



<ul>

<li><strong>Raspberry Pi</strong> – Microcontroller</li>

<li><strong>NEO-6M GPS module</strong> – Records Latitude & Longitude coordinates, time, elevation, etc... </li>

<li><strong>16x2 I2C LCD display</strong> – Display track info</li>

<li><strong>Push Button</strong> – Optional physical feedback, start/stop</li>

<li><strong>Breadboard</strong> – Testing purposes</li>



</ul>



<h3>Backend</h3>



<ul>

<li><strong>Java</strong> – Backend programming language</li>

<li><strong>Spring Boot</strong> – REST API and application development</li>

<li><strong>Spring Data JPA</strong> – Database operations and ORM</li>

<li><strong>Hibernate</strong> – Object-relational mapping</li>

<li><strong>Maven</strong> – Dependency management and build automation</li>

</ul>



<h3>Frontend</h3>



<ul>

<li><strong>React.js</strong> – User interface development</li>

<li><strong>JavaScript</strong> – Frontend programming language</li>

<li><strong>HTML5 \&amp; CSS3</strong> – Structure and styling</li>

<li><strong>Axios / Fetch API</strong> – HTTP communication with the backend</li>

</ul>



<h3>Database</h3>



<ul>

<li><strong>PostgreSQL</strong> – Relational database management system</li>

</ul>



<h3>Development Tools</h3>



<ul>

<li>Git \&amp; GitHub</li>

<li>IntelliJ IDEA / Eclipse</li>

<li>Visual Studio Code</li>

<li>Postman</li>

<li>pgAdmin</li>

</ul>



<h2>⚙️ Prerequisites</h2>



<p>Make sure the following software is installed before getting started:</p>



<ul>

<li>Java JDK 17 or later (depending on your Spring Boot version)</li>

<li>Node.js and npm</li>

<li>PostgreSQL</li>

<li>Maven (or use the Maven Wrapper)</li>

<li>Git</li>

</ul>

<h2>🛠️ Raspberry Pi Configuration </h2>
<h3>1. Install OS on raspberry pi and setup GPS Module</h3>
<h3>2. Breadboard wiring</h3>
<p align="center">
  <img src="demo-pics-and-schematics\mdl-breadboard.png" alt="breadboard-wiring" width="400">
</p>
<p align="center">
  <img src="demo-pics-and-schematics\mdl-breadboard-setup-example.jpeg" alt="raspberry pi and modules example setup" width="400">
</p>


<h2>🛠️ Installation and Setup</h2>



<h3>1. Clone the Repository</h3>



bash

git clone https://github.com/jeanchoi62/moto-data-logging.git





<p>Navigate to the project directory:</p>



bash

cd moto-data-logging





<h3>2. Configure PostgreSQL</h3>



<p>Create a PostgreSQL database:</p>



sql

CREATE DATABASE your\_database\_name;





<p>Update your backend configuration in:</p>



<code>backend/src/main/resources/application.properties</code>



properties

spring.datasource.url=jdbc:postgresql://localhost:5432/your\_database\_name

spring.datasource.username=your\_username

spring.datasource.password=your\_password



spring.datasource.driver-class-name=org.postgresql.Driver



spring.jpa.hibernate.ddl-auto=update

spring.jpa.show-sql=true

spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect



server.port=8080





<blockquote>

<strong>🔐 Security Note:</strong> Do not commit database credentials or other secrets to GitHub. Use environment variables or an external configuration file for sensitive values.

</blockquote>



<h3>3. Run the Spring Boot Backend</h3>



<p>Navigate to the backend directory:</p>



bash

cd backend





<p>Run the application using Maven:</p>



bash

mvn spring-boot:run





<p>Alternatively, build and run the JAR:</p>



bash

mvn clean package

java -jar target/\*.jar





<p>The backend API will be available at:</p>



text

http://localhost:8080





<h3>4. Run the React Frontend</h3>



<p>Open another terminal and navigate to the frontend directory:</p>



bash

cd frontend





<p>Install dependencies:</p>



bash

npm install





<p>Start the React development server:</p>



bash

npm start





<p>For projects created with Vite, use:</p>



bash

npm run dev





<p>The frontend will typically be available at:</p>



text

http://localhost:3000





<p>For Vite, the default address is usually:</p>



text

http://localhost:5173





<h2>🔗 Application Architecture</h2>



<p>The application follows a three-tier architecture:</p>



text

+-------------------------+

|                         |

|      React Frontend     |

|       (UI Layer)        |

|                         |

+------------+------------+

&#x20;            |

&#x20;            | HTTP / REST API

&#x20;            | JSON

&#x20;            v

+-------------------------+

|                         |

|     Spring Boot API     |

|    (Business Logic)     |

|                         |

+------------+------------+

&#x20;            |

&#x20;            | Spring Data JPA

&#x20;            | Hibernate

&#x20;            v

+-------------------------+

|                         |

|       PostgreSQL        |

|      (Data Layer)       |

|                         |

+-------------------------+





<h2>📡 API Endpoints</h2>



<p>Document your application's REST API endpoints here.</p>



<table>

<thead>

<tr>

<th>Method</th>

<th>Endpoint</th>

<th>Description</th>

</tr>

</thead>

<tbody>

<tr>

<td><code>GET</code></td>

<td><code>/api/resource</code></td>

<td>Retrieve all resources</td>

</tr>

<tr>

<td><code>GET</code></td>

<td><code>/api/resource/{id}</code></td>

<td>Retrieve a resource by ID</td>

</tr>

<tr>

<td><code>POST</code></td>

<td><code>/api/resource</code></td>

<td>Create a new resource</td>

</tr>

<tr>

<td><code>PUT</code></td>

<td><code>/api/resource/{id}</code></td>

<td>Update an existing resource</td>

</tr>

<tr>

<td><code>DELETE</code></td>

<td><code>/api/resource/{id}</code></td>

<td>Delete a resource</td>

</tr>

</tbody>

</table>



<blockquote>

Replace these example endpoints with your actual API routes.

</blockquote>



<h2>🧪 Testing</h2>



<h3>Backend Testing</h3>



<p>Run Spring Boot tests:</p>



bash

cd backend

mvn test





<h3>Frontend

