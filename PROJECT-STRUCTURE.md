# Project Structure Explanation

## Why Our Project Structure Is Different

Our repository, `CAPSTONE-PROJECT-1`, follows the architecture and
technologies used in our actual implementation. It does not need to have
exactly the same folders or files as the reference repository,
`FCAIT-PG/Capstone-Sample`.

The reference repository is a sample/template. Its folder structure is
an example, not a mandatory structure that every project must copy.

## Frontend: Why Are the HTML Files Inside the Backend?

Our project uses **Spring Boot with Thymeleaf** to implement the user
interface.

Thymeleaf is a server-side template engine. Therefore, its HTML pages
are stored in the Spring Boot application's standard templates
directory:

``` text
backend/
└── api-sentinel/
    └── src/
        └── main/
            └── resources/
                └── templates/
                    ├── alerts.html
                    ├── api-inventory.html
                    ├── applications.html
                    ├── dashboard.html
                    ├── incidents.html
                    ├── login.html
                    ├── monitoring.html
                    └── reports.html
```

For this reason, our HTML pages are correctly located inside
`backend/api-sentinel/src/main/resources/templates/`. They should not be
moved to `frontend/`, because the Spring Boot application uses them as
Thymeleaf templates.

The reference repository contains a separate path such as
`frontend/web`. That structure is suitable for a separately organized
frontend application. Our implementation uses a different approach: the
frontend pages are rendered and served by the Spring Boot application.

## Purpose of Our Main Folders

  -----------------------------------------------------------------------
  Folder/File                         Purpose
  ----------------------------------- -----------------------------------
  `backend/`                          Contains the Spring Boot
                                      application projects, including API
                                      discovery and API monitoring
                                      functionality.

  `backend/api-sentinel/`             Contains the API Sentinel
                                      application, including Java source
                                      code, resources, and Thymeleaf HTML
                                      templates.

  `backend/api-discovery-demo/`       Contains the API discovery
                                      demonstration project.

  `docs/`                             Contains project documentation,
                                      diagrams, and screenshots.

  `ppt/`                              Contains the project presentation
                                      PDF.

  `frontend/`                         Reserved for a separately managed
                                      frontend if one is added in the
                                      future. The current user interface
                                      is already implemented through
                                      Thymeleaf templates in the backend.

  `ml/`                               Reserved for machine-learning code
                                      if it becomes part of the
                                      implemented project.
  -----------------------------------------------------------------------

## Conclusion

Our project structure is different because it reflects the technologies
and implementation approach actually used in our project. The HTML files
are not missing; they are stored in the correct Spring Boot Thymeleaf
templates directory.

A separate `frontend/web` folder is not required for this architecture.
The reference repository is useful as a guide, but matching its folder
structure exactly is not necessary.

Our folder structure is therefore intentional and appropriate for the
current implementation.
