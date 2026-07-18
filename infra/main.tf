# Hypothetical deployment sketch for the uptime monitor MVP on AWS.
# Illustrative only: no remote state backend, no exact version pins, security
# groups simplified for readability. Not intended to be applied as-is.

provider "aws" {
  region = "us-east-1"
}

# --- Networking -------------------------------------------------------

resource "aws_vpc" "main" {
  cidr_block = "10.0.0.0/16"
}

resource "aws_subnet" "public" {
  count             = 2
  vpc_id            = aws_vpc.main.id
  cidr_block        = cidrsubnet(aws_vpc.main.cidr_block, 8, count.index)
  availability_zone = data.aws_availability_zones.available.names[count.index]
}

data "aws_availability_zones" "available" {
  state = "available"
}

# --- Container registry & compute -------------------------------------

resource "aws_ecr_repository" "backend" {
  name = "uptime-monitor-backend"
}

resource "aws_ecr_repository" "frontend" {
  name = "uptime-monitor-frontend"
}

resource "aws_ecs_cluster" "main" {
  name = "uptime-monitor"
}

# One Fargate service per container, mirroring the local docker-compose
# topology: frontend (nginx) talks to backend over the ALB, backend talks
# to RDS.
resource "aws_ecs_task_definition" "backend" {
  family                   = "uptime-monitor-backend"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = "256"
  memory                   = "512"
  container_definitions = jsonencode([{
    name  = "backend"
    image = "${aws_ecr_repository.backend.repository_url}:latest"
    portMappings = [{ containerPort = 8080 }]
    environment = [
      { name = "SPRING_DATASOURCE_URL", value = "jdbc:postgresql://${aws_db_instance.postgres.endpoint}/uptime_monitor" }
    ]
    secrets = [
      { name = "SPRING_DATASOURCE_PASSWORD", valueFrom = aws_secretsmanager_secret.db_password.arn }
    ]
  }])
}

resource "aws_ecs_service" "backend" {
  name            = "backend"
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.backend.arn
  desired_count   = 1
  launch_type     = "FARGATE"
  network_configuration {
    subnets = aws_subnet.public[*].id
  }
}

# --- Database -----------------------------------------------------------

resource "aws_db_instance" "postgres" {
  identifier        = "uptime-monitor-db"
  engine            = "postgres"
  engine_version    = "16"
  instance_class    = "db.t4g.micro"
  allocated_storage = 20
  db_name           = "uptime_monitor"
  username          = "uptime"
  password          = random_password.db_password.result
  skip_final_snapshot = true
}

resource "random_password" "db_password" {
  length  = 20
  special = false
}

resource "aws_secretsmanager_secret" "db_password" {
  name = "uptime-monitor/db-password"
}

# --- Static frontend (alternative to an ECS-hosted nginx container) -----
# For a pure static build, S3 + CloudFront is simpler and cheaper than a
# Fargate service. Swap this in if the frontend doesn't need server-side
# proxying (i.e. the ALB routes /api directly to the backend service).

resource "aws_s3_bucket" "frontend" {
  bucket = "uptime-monitor-frontend"
}
