/** @type {import('tailwindcss').Config} */
export default {
    content: [
        "./index.html",
        "./src/**/*.{js,ts,jsx,tsx}",
    ],
    theme: {
        extend: {
            colors: {
                coffee: {
                    50: '#fdf8f6',
                    100: '#f2e8e5',
                    200: '#eaddd7',
                    300: '#e0cec7',
                    400: '#d2bab0',
                    500: '#a77f71', // Primary Brown
                    600: '#8a6256',
                    700: '#6f4e44',
                    800: '#583e36',
                    900: '#44302b',
                }
            }
        },
    },
    plugins: [],
}
