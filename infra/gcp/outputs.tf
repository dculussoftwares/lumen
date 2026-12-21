output "google_services_json" {
  description = "Base64 of app/google-services.json."
  value       = data.google_firebase_android_app_config.app.config_file_contents
}
