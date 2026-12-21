variable "owner" {
  description = "GitHub organization that owns the repository."
  type        = string
  default     = "dculussoftwares"
}

variable "repository" {
  description = "Repository whose environments are managed here."
  type        = string
  default     = "lumen"
}
