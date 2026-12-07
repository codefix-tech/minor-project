import 'package:flutter/foundation.dart';
import '../../../core/network/api_client.dart';

/// Handles splash-screen initialization logic.
class SplashController {
  /// Whether the app has finished its startup work.
  bool get isInitialized => _isInitialized;
  bool _isInitialized = false;

  /// Result of the auth-state check. `null` until initialization completes.
  bool? get isAuthenticated => _isAuthenticated;
  bool? _isAuthenticated;

  String? _activeRole;
  String? get activeRole => _activeRole;

  /// Performs startup initialization and checks stored session state.
  Future<void> initialize() async {
    try {
      await _checkAuthState();
      _isInitialized = true;
    } catch (e) {
      debugPrint('SplashController.initialize failed: $e');
      _isInitialized = true;
      _isAuthenticated = false;
    }
  }

  Future<void> _checkAuthState() async {
    final token = await ApiClient.getToken();
    if (token == null || token.isEmpty) {
      _isAuthenticated = false;
      return;
    }

    final profileRes = await ApiClient.get('/users/profile');
    if (profileRes.success) {
      _activeRole = await ApiClient.getActiveRole();
      _isAuthenticated = true;
      return;
    }

    if (profileRes.statusCode == 401) {
      await ApiClient.clearSession();
    }
    _isAuthenticated = false;
  }
}

